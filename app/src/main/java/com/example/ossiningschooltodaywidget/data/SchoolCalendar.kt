package com.example.ossiningschooltodaywidget.data

import java.text.SimpleDateFormat
import java.util.*

/**
 * School calendar logic matching the website implementation
 */
object SchoolCalendar {
    
    // School day offsets for each school relative to the district-wide day count
    private val SCHOOL_DAY_OFFSETS = mapOf(
        "Park" to 0,
        "Brookside" to 0,
        "Claremont" to 0,
        "Roosevelt" to 0,
        "AMD" to 0,
        "OHS" to 0
    )
    
    // Date-specific overrides for schools
    // Format: 'YYYY-MM-DD'
    private val SCHOOL_DATE_OVERRIDES = mapOf(
        "Park" to emptyMap<String, String>(),
        "Brookside" to emptyMap<String, String>(),
        "Claremont" to emptyMap<String, String>(),
        "Roosevelt" to emptyMap<String, String>(),
        "AMD" to emptyMap<String, String>(),
        "OHS" to emptyMap<String, String>()
    )
    
    data class SchoolDay(
        val dayNumber: String, // "closed" or a number
        val source: String // "offset", "override", or "base"
    )
    
    /**
     * Calculate the adjusted day number for a specific school
     */
    fun getSchoolDay(baseDayNumber: String?, school: String, date: Date = Date()): SchoolDay {
        // Check for date-specific override first
        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date)
        val schoolOverrides = SCHOOL_DATE_OVERRIDES[school] ?: emptyMap()
        val override = schoolOverrides[dateStr]
        
        if (override != null) {
            if (override == "closed") {
                return SchoolDay("closed", "override")
            }
            // Extract number from "day-X" format
            val dayMatch = Regex("day-(\\d+)").find(override)
            if (dayMatch != null) {
                return SchoolDay(dayMatch.groupValues[1], "override")
            }
        }
        
        // Apply school-specific offset
        val baseNumber = baseDayNumber?.toIntOrNull()
        if (baseNumber == null) {
            return SchoolDay("closed", "base")
        }
        
        val offset = SCHOOL_DAY_OFFSETS[school] ?: 0
        val adjustedDay = baseNumber + offset
        
        return SchoolDay(
            adjustedDay.toString(),
            if (offset == 0) "base" else "offset"
        )
    }
    
    /**
     * Convert day number to cycle day key (A/B for high schools, 1-6 for elementary)
     */
    fun getDayKey(dayNumber: String, school: String): String? {
        val dayNum = dayNumber.toIntOrNull() ?: return null
        
        return when (school) {
            "AMD", "OHS" -> {
                // High schools: A/B cycle
                if (dayNum % 2 == 1) "A" else "B"
            }
            else -> {
                // Elementary: 1-6 cycle
                val cycleDay = ((dayNum - 1) % 6) + 1
                cycleDay.toString()
            }
        }
    }
}