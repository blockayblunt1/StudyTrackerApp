# AI Feature: Smart Study Coach

## Overview
The **Smart Study Coach** is an AI-like feature that analyzes your study patterns and provides personalized recommendations to help you improve your learning habits. It uses intelligent algorithms to detect trends, identify issues, and offer actionable insights.

## Feature Description (Under 300 words)

The Smart Study Coach analyzes your study sessions from the past 7 days and generates up to 3 personalized recommendations. It uses pattern recognition and data analysis to provide insights across five key areas:

### 1. **Focus Level Analysis**
- Detects low-focus patterns (3+ sessions with focus ≤2)
- Identifies subjects where focus is consistently low
- Celebrates excellent focus (average ≥4.0/5)
- Suggests strategies like shorter study blocks with breaks

### 2. **Subject Balance Monitoring**
- Compares time spent across different subjects
- Alerts when one subject dominates (3x more time than another)
- Recommends balancing your study schedule
- Tracks neglected subjects from your subject list

### 3. **Streak Detection & Motivation**
- Recognizes consecutive study days (3+ day streaks)
- Celebrates current streaks with encouraging messages
- Reminds you to maintain broken streaks
- Motivates consistency in study habits

### 4. **Study Time Insights**
- Tracks total weekly study time
- Encourages impressive dedication (5+ hours)
- Suggests gradual increases for low study time (<60 min)
- Provides context on your progress

### 5. **Neglected Subject Alerts**
- Compares studied subjects with your subject list from the API
- Identifies subjects you haven't studied recently
- Suggests reviewing forgotten topics
- Helps maintain comprehensive coverage

## Technical Implementation

- **Pattern Recognition**: Analyzes session data using groupBy, filtering, and statistical calculations
- **Real-time Updates**: Uses Kotlin Flow to reactively update recommendations as data changes
- **Smart Algorithms**: Implements streak detection, ratio analysis, and threshold-based triggers
- **MVVM Architecture**: Follows clean architecture with Repository → ViewModel → View flow
- **User-Friendly UI**: Displays recommendations in a blue-tinted card with emoji icons for visual clarity

The feature continuously learns from your behavior and adapts recommendations to your specific study patterns, making it feel like a personalized AI coach.
