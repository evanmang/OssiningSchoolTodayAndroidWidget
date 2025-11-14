package com.example.ossiningschooltodaywidget.data

import kotlinx.serialization.Serializable

@Serializable
data class MenuResponse(
    val items: List<String>
)

@Serializable
data class SchoolDayResponse(
    val dayNumber: String? = null
)

@Serializable
data class Profile(
    val studentName: String,
    val school: String,
    val meals: List<String>,
    val specials: Map<String, List<String>>,
    val gradientStart: String,
    val gradientEnd: String,
    val textColor: String,
    val originalUrl: String? = null,
    val apiUrl: String,
    val schoolCodes: Map<String, String>,
    val language: String,
    val specialsEmojis: Map<String, String>,
    val specialsTranslations: Map<String, Map<String, String>>,
    val mealTranslations: Map<String, Map<String, String>>,
    val generalTranslations: Map<String, Map<String, String>>,
    val schoolDayApiUrl: String,
    val schoolDayOffsets: Map<String, Int>,
    val schoolDateOverrides: Map<String, Map<String, String>>
)

@Serializable
data class WidgetData(
    val childName: String,
    val school: String,
    val dayText: String? = null,
    val specialsText: String? = null,
    val isSchoolDay: Boolean = false,
    val breakfastItems: List<String> = emptyList(),
    val lunchItems: List<String> = emptyList(),
    val updated: String
)