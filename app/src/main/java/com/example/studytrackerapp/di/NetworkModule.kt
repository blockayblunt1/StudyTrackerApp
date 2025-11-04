package com.example.studytrackerapp.di

import com.example.studytrackerapp.data.remote.SubjectService
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

object NetworkModule {
    private val logger = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BASIC
    }
    private val okHttp = OkHttpClient.Builder()
        .addInterceptor(logger)
        .build()

    fun subjectService(): SubjectService =
        Retrofit.Builder()
            .baseUrl(SubjectService.BASE_URL)
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(SubjectService::class.java)
}
