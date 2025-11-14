package com.example.ossiningschooltodaywidget.data

import kotlinx.serialization.Serializable

@Serializable
data class SchoolInfo(
    val childName: String,
    val school: String,
    val schedule: String,
    val nextSchool: String,
    val nextSchedule: String,
    val nextDay: String,
    val period: String,
    val periodDescription: String,
    val periodTime: String,
    val updated: String,
    val gradientStart: String? = null,
    val gradientEnd: String? = null,
    val textColor: String? = null,
    val originalUrl: String? = null,
    val breakfastItems: List<String> = emptyList(),
    val lunchItems: List<String> = emptyList(),
    val breakfastLabel: String = "Breakfast:",
    val lunchLabel: String = "Lunch:",
    val noSchoolLabel: String = "No school today"
)
