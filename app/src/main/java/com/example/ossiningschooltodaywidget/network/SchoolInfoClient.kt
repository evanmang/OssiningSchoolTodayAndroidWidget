package com.example.ossiningschooltodaywidget.network

import com.example.ossiningschooltodaywidget.data.SchoolInfo
import com.example.ossiningschooltodaywidget.data.MenuResponse
import com.example.ossiningschooltodaywidget.data.SchoolDayResponse
import com.example.ossiningschooltodaywidget.data.WidgetData
import com.example.ossiningschooltodaywidget.data.Profile
import com.example.ossiningschooltodaywidget.data.SchoolCalendar
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.android.Android
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.HttpRedirect
import io.ktor.client.request.get
import io.ktor.client.request.headers
import io.ktor.http.append
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SchoolInfoClient {
    
    private val client = HttpClient(Android) {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
            })
        }
        install(HttpRedirect) {
            checkHttpMethod = false
            allowHttpsDowngrade = false
        }
    }

    suspend fun getSchoolInfo(profile: Profile): SchoolInfo? {
        return try {
            android.util.Log.d("SchoolInfoClient", "Processing profile for: ${profile.studentName}")
            fetchDataFromProfile(profile)
        } catch (e: Exception) {
            android.util.Log.e("SchoolInfoClient", "Error fetching school info for profile", e)
            null
        }
    }
    
    private suspend fun fetchDataFromProfile(profile: Profile): SchoolInfo? {
        return try {
            android.util.Log.d("SchoolInfoClient", "Fetching data for profile:")
            android.util.Log.d("SchoolInfoClient", "  Name: ${profile.studentName}")
            android.util.Log.d("SchoolInfoClient", "  School: ${profile.school}")
            android.util.Log.d("SchoolInfoClient", "  Meals: ${profile.meals}")
            android.util.Log.d("SchoolInfoClient", "  Specials keys: ${profile.specials.keys}")
            
            // Get today's date in the required format
            val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val today = dateFormat.format(Date())
            
            android.util.Log.d("SchoolInfoClient", "Using API URL: ${profile.apiUrl}, date: $today")
            
            // Fetch school day information with retry logic
            val dayResponse = try {
                android.util.Log.d("SchoolInfoClient", "Fetching school day info...")
                
                var lastException: Exception? = null
                var result: SchoolDayResponse? = null
                
                for (attempt in 0..2) {
                    try {
                        if (attempt > 0) {
                            android.util.Log.d("SchoolInfoClient", "Retrying API call, attempt ${attempt + 1}")
                            delay(1000L * attempt) // Progressive delay
                        }
                        
                        android.util.Log.d("SchoolInfoClient", "Making HTTP request to: ${profile.schoolDayApiUrl}")
                        val response = client.get(profile.schoolDayApiUrl) {
                            headers {
                                append("User-Agent", "OssiningSchoolWidget/1.0")
                                append("Accept", "application/json")
                            }
                        }
                        android.util.Log.d("SchoolInfoClient", "HTTP response status: ${response.status}")
                        android.util.Log.d("SchoolInfoClient", "Response content type: ${response.headers["Content-Type"]}")
                        
                        val bodyText = response.body<String>()
                        android.util.Log.d("SchoolInfoClient", "Raw response body: $bodyText")
                        
                        result = Json { ignoreUnknownKeys = true }.decodeFromString<SchoolDayResponse>(bodyText)
                        android.util.Log.d("SchoolInfoClient", "Successfully parsed response: $result")
                        break
                    } catch (e: Exception) {
                        android.util.Log.w("SchoolInfoClient", "Attempt ${attempt + 1} failed: ${e.message}")
                        lastException = e
                        if (attempt == 2) {
                            throw lastException
                        }
                    }
                }
                
                result ?: throw (lastException ?: Exception("Unknown error"))
                
            } catch (e: Exception) {
                android.util.Log.e("SchoolInfoClient", "Failed to fetch day info from Google Apps Script after retries", e)
                android.util.Log.e("SchoolInfoClient", "Exception type: ${e.javaClass.simpleName}")
                android.util.Log.e("SchoolInfoClient", "Exception message: ${e.message}")
                android.util.Log.e("SchoolInfoClient", "Exception cause: ${e.cause}")
                throw e  // Re-throw to see the actual error
            }
            
            android.util.Log.d("SchoolInfoClient", "Day response: ${dayResponse.dayNumber}")
            
            // Use school calendar logic to process the day number (matching the website)
            val rawDayNumber = dayResponse.dayNumber
            val schoolDay = if (rawDayNumber == null || rawDayNumber == "No School Today") {
                SchoolCalendar.SchoolDay("closed", "base")
            } else {
                SchoolCalendar.getSchoolDay(rawDayNumber, profile.school)
            }
            
            val dayKey = if (schoolDay.dayNumber == "closed") {
                null
            } else {
                SchoolCalendar.getDayKey(schoolDay.dayNumber, profile.school)
            }
            
            android.util.Log.d("SchoolInfoClient", "School day: ${schoolDay.dayNumber}, day key: $dayKey")
            
            val isSchoolDay = dayKey != null
            
            // Fetch menu data if it's a school day OR for testing purposes
            val breakfastItems = mutableListOf<String>()
            val lunchItems = mutableListOf<String>()
            
            // Only fetch menu data if it's a school day (matching website logic)
            if (isSchoolDay && profile.meals.isNotEmpty()) {
                android.util.Log.d("SchoolInfoClient", "School codes: ${profile.schoolCodes}")
                
                if (profile.meals.contains("breakfast")) {
                    val accountCode = profile.schoolCodes["breakfast"]
                    if (accountCode != null) {
                        try {
                            android.util.Log.d("SchoolInfoClient", "Fetching breakfast menu with code: $accountCode")
                            val menuResponse = client.get("${profile.apiUrl}?account=$accountCode&date=$today&lang=${profile.language}").body<MenuResponse>()
                            breakfastItems.addAll(menuResponse.items.take(6)) // Limit items for widget space
                            android.util.Log.d("SchoolInfoClient", "Breakfast items: ${breakfastItems.size}")
                        } catch (e: Exception) {
                            android.util.Log.e("SchoolInfoClient", "Error fetching breakfast menu", e)
                        }
                    }
                }
                
                if (profile.meals.contains("lunch")) {
                    val accountCode = profile.schoolCodes["lunch"]
                    if (accountCode != null) {
                        try {
                            android.util.Log.d("SchoolInfoClient", "Fetching lunch menu with code: $accountCode")
                            val menuResponse = client.get("${profile.apiUrl}?account=$accountCode&date=$today&lang=${profile.language}").body<MenuResponse>()
                            lunchItems.addAll(menuResponse.items.take(6)) // Limit items for widget space
                            android.util.Log.d("SchoolInfoClient", "Lunch items: ${lunchItems.size}")
                        } catch (e: Exception) {
                            android.util.Log.e("SchoolInfoClient", "Error fetching lunch menu", e)
                        }
                    }
                }
            }
            
            // Calculate day text and specials using the processed day information
            val dayText = calculateDayText(schoolDay.dayNumber, dayKey, profile.school, profile.language, profile.generalTranslations)
            val specialsText = calculateSpecialsText(dayKey, profile.specials, profile.specialsEmojis, profile.language, profile.specialsTranslations)
            
            android.util.Log.d("SchoolInfoClient", "Day text: $dayText, Specials: $specialsText")
            
            // Get translated labels from generalTranslations
            val lang = profile.language
            val breakfastLabel = profile.mealTranslations[lang]?.get("breakfast") ?: "Breakfast:"
            val lunchLabel = profile.mealTranslations[lang]?.get("lunch") ?: "Lunch:"
            val noSchoolLabel = profile.generalTranslations[lang]?.get("noSchool") ?: "No school today"
            
            // Convert to SchoolInfo format
            val schoolInfo = SchoolInfo(
                childName = profile.studentName,
                school = profile.school,
                schedule = dayText ?: noSchoolLabel,
                nextSchool = "", // Not used for this integration
                nextSchedule = "",
                nextDay = "",
                period = if (breakfastItems.isNotEmpty() && lunchItems.isNotEmpty()) "Both" 
                        else if (breakfastItems.isNotEmpty()) "Breakfast"
                        else if (lunchItems.isNotEmpty()) "Lunch"
                        else "None",
                periodDescription = (breakfastItems + lunchItems).take(8).joinToString(", "),
                periodTime = specialsText ?: "",
                updated = SimpleDateFormat("HH:mm", Locale.US).format(Date()),
                gradientStart = profile.gradientStart,
                gradientEnd = profile.gradientEnd,
                textColor = profile.textColor,
                originalUrl = profile.originalUrl,
                breakfastItems = breakfastItems.take(4),
                lunchItems = lunchItems.take(4),
                breakfastLabel = breakfastLabel,
                lunchLabel = lunchLabel,
                noSchoolLabel = noSchoolLabel
            )
            
            android.util.Log.d("SchoolInfoClient", "Created SchoolInfo: ${schoolInfo.childName}, period: ${schoolInfo.period}")
            schoolInfo
            
        } catch (e: Exception) {
            android.util.Log.e("SchoolInfoClient", "Error processing profile data", e)
            null
        }
    }
    
    private fun calculateDayText(
        dayNumber: String, 
        dayKey: String?, 
        school: String,
        language: String,
        generalTranslations: Map<String, Map<String, String>>
    ): String {
        android.util.Log.d("SchoolInfoClient", "Calculating day text for: $dayNumber, dayKey: $dayKey, school: $school, language: $language")
        
        val noSchoolLabel = generalTranslations[language]?.get("noSchool") ?: "No School Today"
        val dayLabel = generalTranslations[language]?.get("day") ?: "Day"
        
        if (dayNumber == "closed" || dayKey == null) {
            return noSchoolLabel
        }
        
        return when (school) {
            "AMD", "OHS" -> {
                // A/B day schools - dayKey is already "A" or "B"
                "$dayLabel $dayKey"
            }
            else -> {
                // 6-day cycle schools - dayKey is "1"-"6"
                "$dayLabel $dayKey"
            }
        }
    }
    
    private fun calculateSpecialsText(
        dayKey: String?, 
        specials: Map<String, List<String>>, 
        specialsEmojis: Map<String, String>,
        language: String,
        specialsTranslations: Map<String, Map<String, String>>
    ): String? {
        if (dayKey == null) return null
        
        val specialsForDay = specials[dayKey]
        return if (!specialsForDay.isNullOrEmpty()) {
            specialsForDay.joinToString(" • ") { special ->
                // Get translated special name
                val translatedSpecial = specialsTranslations[language]?.get(special) ?: special
                val emoji = specialsEmojis[special]
                if (emoji != null) "$emoji $translatedSpecial" else translatedSpecial
            }
        } else {
            null
        }
    }
}
