package com.example.studytrackerapp.ui

import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import android.app.DatePickerDialog
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import androidx.activity.viewModels
import androidx.core.widget.addTextChangedListener
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.studytrackerapp.R
import com.example.studytrackerapp.databinding.ActivityMainBinding
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.github.mikephil.charting.formatter.PercentFormatter
import com.github.mikephil.charting.utils.ColorTemplate
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.round

class MainActivity : AppCompatActivity() {

    private lateinit var b: ActivityMainBinding
    private val vm: MainViewModel by viewModels()
    private val adapter = SessionsAdapter()
    private val recommendationsAdapter = RecommendationsAdapter()
    private var subjectSpinnerInitialized = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)

        b.rvSessions.layoutManager = LinearLayoutManager(this)
        b.rvSessions.adapter = adapter

        b.rvRecommendations.layoutManager = LinearLayoutManager(this)
        b.rvRecommendations.adapter = recommendationsAdapter

        setupPieChart()
        setupRecommendations()
        setupFilters()

        b.fabAddSession.setOnClickListener {
            startActivity(Intent(this, AddSessionActivity::class.java))
        }

        b.topAppBar.setOnMenuItemClickListener { menuItem ->
            when (menuItem.itemId) {
                R.id.action_theme -> {
                    toggleTheme()
                    true
                }
                else -> false
            }
        }

        lifecycleScope.launch {
            vm.uiState.collectLatest { state ->
                state.summary?.let { sum ->
                    b.tvTotalMinutes.text = "Total this week: ${sum.totalMinutesThisWeek} min"
                    b.tvMostSubject.text = "Most studied: ${sum.mostStudiedSubjectThisWeek ?: "-"}"
                    b.tvAvgFocus.text = "Avg focus: ${"%.1f".format(sum.averageFocusThisWeek)}"
                    b.rbAvgFocus.rating = round(sum.averageFocusThisWeek * 2).toFloat() / 2f
                }
                adapter.submit(state.sessions)
            }
        }
    }

    private fun setupRecommendations() {
        lifecycleScope.launch {
            vm.recommendations.collectLatest { recommendations ->
                recommendationsAdapter.submit(recommendations)
            }
        }
    }

    private fun setupPieChart() {
        // Configure pie chart appearance
        b.pieChart.apply {
            setUsePercentValues(true)
            description.isEnabled = false
            isDrawHoleEnabled = true
            setHoleColor(Color.TRANSPARENT)
            holeRadius = 40f
            transparentCircleRadius = 45f
            setDrawCenterText(true)
            centerText = "Study Time\nDistribution"
            setDrawEntryLabels(true)
            legend.isEnabled = true
        }

        // Observe chart data
        lifecycleScope.launch {
            vm.chartData.collectLatest { chartData ->
                if (chartData.isEmpty()) {
                    b.pieChart.clear()
                    b.pieChart.centerText = "No data\navailable"
                    return@collectLatest
                }

                val entries = chartData.map { data ->
                    PieEntry(data.percentage, "${data.subjectName}\n${data.totalMinutes}m")
                }

                val dataSet = PieDataSet(entries, "").apply {
                    sliceSpace = 3f
                    selectionShift = 5f
                    valueTextSize = 12f
                    valueTextColor = Color.WHITE
                    
                    // Use colorful material colors
                    colors = listOf(
                        Color.parseColor("#FF6B6B"), // Red
                        Color.parseColor("#4ECDC4"), // Teal
                        Color.parseColor("#45B7D1"), // Blue
                        Color.parseColor("#FFA07A"), // Orange
                        Color.parseColor("#98D8C8"), // Mint
                        Color.parseColor("#F7B731"), // Yellow
                        Color.parseColor("#5F27CD"), // Purple
                        Color.parseColor("#00D2D3")  // Cyan
                    )
                }

                val pieData = PieData(dataSet).apply {
                    setValueFormatter(PercentFormatter(b.pieChart))
                    setValueTextSize(11f)
                    setValueTextColor(Color.WHITE)
                }

                b.pieChart.data = pieData
                b.pieChart.invalidate()
                b.pieChart.animateY(1000)
            }
        }
    }

    private fun setupFilters() {
        // Setup subject spinner with subjects from sessions (only once)
        if (!subjectSpinnerInitialized) {
            lifecycleScope.launch {
                vm.uiState.collect { state ->
                    if (state.sessions.isNotEmpty() && !subjectSpinnerInitialized) {
                        // Get unique subjects from current sessions
                        val sessionSubjects = state.sessions.map { it.subjectName }.distinct().sorted()
                        val subjectNames = listOf("All") + sessionSubjects
                        
                        val spinnerAdapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_item, subjectNames)
                        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                        b.spinnerSubject.adapter = spinnerAdapter
                        subjectSpinnerInitialized = true
                    }
                }
            }
        }

        // Set spinner selection listener
        b.spinnerSubject.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val selected = parent?.getItemAtPosition(position) as? String
                vm.setSubjectFilter(if (selected == "All") null else selected)
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        // Date From picker
        b.etDateFrom.setOnClickListener {
            showDatePicker { date ->
                b.etDateFrom.setText(date.format(DateTimeFormatter.ISO_LOCAL_DATE))
                vm.setDateFromFilter(date)
            }
        }

        // Date To picker
        b.etDateTo.setOnClickListener {
            showDatePicker { date ->
                b.etDateTo.setText(date.format(DateTimeFormatter.ISO_LOCAL_DATE))
                vm.setDateToFilter(date)
            }
        }

        // Focus level range
        b.etFocusMin.addTextChangedListener {
            updateFocusRangeFilter()
        }
        b.etFocusMax.addTextChangedListener {
            updateFocusRangeFilter()
        }

        // Notes search
        b.etNotesSearch.addTextChangedListener {
            val search = it?.toString()?.trim()
            vm.setNotesSearchFilter(if (search.isNullOrEmpty()) null else search)
        }

        // Clear filters button
        b.btnClearFilters.setOnClickListener {
            clearFilterUI()
            vm.clearFilters()
        }
    }

    private fun showDatePicker(onDateSelected: (LocalDate) -> Unit) {
        val today = LocalDate.now()
        val picker = DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                onDateSelected(LocalDate.of(year, month + 1, dayOfMonth))
            },
            today.year,
            today.monthValue - 1,
            today.dayOfMonth
        )
        picker.show()
    }

    private fun updateFocusRangeFilter() {
        val min = b.etFocusMin.text?.toString()?.toIntOrNull()
        val max = b.etFocusMax.text?.toString()?.toIntOrNull()
        vm.setFocusRangeFilter(min, max)
    }

    private fun clearFilterUI() {
        b.spinnerSubject.setSelection(0)
        b.etDateFrom.setText("")
        b.etDateTo.setText("")
        b.etFocusMin.setText("")
        b.etFocusMax.setText("")
        b.etNotesSearch.setText("")
    }

    private fun toggleTheme() {
        val currentMode = AppCompatDelegate.getDefaultNightMode()
        if (currentMode == AppCompatDelegate.MODE_NIGHT_YES) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
        }
    }
}
