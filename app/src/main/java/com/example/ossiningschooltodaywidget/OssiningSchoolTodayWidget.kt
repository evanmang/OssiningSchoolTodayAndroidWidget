package com.example.ossiningschooltodaywidget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.Spacer
import androidx.glance.layout.height
import androidx.glance.layout.Box
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.text.FontWeight
import androidx.glance.text.FontStyle
import androidx.glance.unit.ColorProvider
import androidx.glance.background
import androidx.glance.ImageProvider
import androidx.compose.ui.graphics.Color
import androidx.glance.GlanceTheme
import androidx.glance.color.ColorProvider as GlanceColorProvider
import com.example.ossiningschooltodaywidget.data.SchoolInfo
import com.example.ossiningschooltodaywidget.data.Profile
import com.example.ossiningschooltodaywidget.network.SchoolInfoClient
import com.example.ossiningschooltodaywidget.data.dataStore
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.first
import androidx.datastore.preferences.core.edit
import androidx.glance.action.clickable
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.action.ActionCallback
import kotlinx.serialization.json.Json
import android.content.Intent
import android.net.Uri
import java.util.concurrent.ConcurrentHashMap

class OssiningSchoolTodayWidget : GlanceAppWidget() {

    private val client = SchoolInfoClient()
    
    companion object {
        private data class CacheEntry(
            val schoolInfo: SchoolInfo,
            val timestamp: Long
        )
        
        private val cache = ConcurrentHashMap<Int, CacheEntry>()
        private const val CACHE_DURATION_MS = 5 * 60 * 1000 // 5 minutes
        
        // Track if widget is in loading state
        private val loadingWidgets = ConcurrentHashMap<Int, Boolean>()
        
        fun clearCache(widgetId: Int) {
            cache.remove(widgetId)
        }
        
        fun setLoading(widgetId: Int, loading: Boolean) {
            if (loading) {
                loadingWidgets[widgetId] = true
            } else {
                loadingWidgets.remove(widgetId)
            }
        }
        
        fun isLoading(widgetId: Int): Boolean {
            return loadingWidgets[widgetId] ?: false
        }
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        android.util.Log.d("WidgetDebug", "=== provideGlance CALLED ===")
        android.util.Log.d("WidgetDebug", "Context: $context")
        android.util.Log.d("WidgetDebug", "GlanceId: $id")
        
        val manager = GlanceAppWidgetManager(context)
        val widgetId = manager.getAppWidgetId(id)
        
        // Try both DataStore and SharedPreferences for debugging
        val allPrefs = context.dataStore.data.first()
        val configFromDataStore = allPrefs[stringPreferencesKey("widget_config_$widgetId")]
        
        val sharedPrefs = context.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)
        val configFromSharedPrefs = sharedPrefs.getString("widget_config_$widgetId", null)
        
        val configJson = configFromSharedPrefs ?: configFromDataStore
        
        android.util.Log.d("WidgetDebug", "=== Widget provideGlance started ===")
        android.util.Log.d("WidgetDebug", "Widget ID: $widgetId")
        android.util.Log.d("WidgetDebug", "Config from DataStore: ${configFromDataStore?.take(100)}")
        android.util.Log.d("WidgetDebug", "Config from SharedPrefs: ${configFromSharedPrefs?.take(100)}")
        android.util.Log.d("WidgetDebug", "Config is null or blank: ${configJson.isNullOrBlank()}")

        if (configJson.isNullOrBlank()) {
            provideContent {
                Column(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(Color(0xFF7B2D35))
                        .padding(16.dp)
                ) {
                    Text(
                        text = "Loading...",
                        style = TextStyle(
                            color = ColorProvider(Color.White),
                            fontWeight = FontWeight.Bold,
                        )
                    )
                    Spacer(modifier = GlanceModifier.height(4.dp))
                    Text(
                        text = "Setting up your widget",
                        style = TextStyle(
                            color = ColorProvider(Color.White),
                        )
                    )
                }
            }
            return
        }

        // Parse the profile from JSON
        val profile = try {
            Json { ignoreUnknownKeys = true }.decodeFromString<Profile>(configJson)
        } catch (e: Exception) {
            android.util.Log.e("WidgetDebug", "Error parsing profile JSON", e)
            provideContent {
                Column(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(Color(0xFF7B2D35))
                        .padding(16.dp)
                ) {
                    Text(
                        text = "Invalid Configuration",
                        style = TextStyle(
                            color = ColorProvider(Color.White),
                            fontWeight = FontWeight.Bold,
                        )
                    )
                    Spacer(modifier = GlanceModifier.height(4.dp))
                    Text(
                        text = "Please reconfigure the widget with valid JSON",
                        style = TextStyle(
                            color = ColorProvider(Color.White),
                        )
                    )
                }
            }
            return
        }

        android.util.Log.d("WidgetDebug", "About to fetch school info for profile: ${profile.studentName}")
        
        // Check cache first
        val cachedEntry = cache[widgetId]
        val now = System.currentTimeMillis()
        
        val schoolInfo = if (cachedEntry != null && (now - cachedEntry.timestamp) < CACHE_DURATION_MS) {
            android.util.Log.d("WidgetDebug", "Using cached data for widget $widgetId")
            cachedEntry.schoolInfo
        } else {
            try {
                withContext(Dispatchers.IO) {
                    android.util.Log.d("WidgetDebug", "Fetching fresh data from API...")
                    val result = client.getSchoolInfo(profile)
                    android.util.Log.d("WidgetDebug", "API returned: $result")
                    
                    // Cache the result
                    if (result != null) {
                        cache[widgetId] = CacheEntry(result, now)
                    }
                    
                    result
                }
            } catch (e: Exception) {
                android.util.Log.e("OssiningWidget", "Network error for profile: ${profile.studentName}", e)
                provideContent {
                    Column(
                        modifier = GlanceModifier
                            .fillMaxSize()
                            .background(parseColor(profile.gradientStart))
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "Network Error",
                            style = TextStyle(
                                color = ColorProvider(parseColor(profile.textColor)),
                                fontWeight = FontWeight.Bold,
                            )
                        )
                        Spacer(modifier = GlanceModifier.height(4.dp))
                        Text(
                            text = "Check your internet connection",
                            style = TextStyle(
                                color = ColorProvider(parseColor(profile.textColor)),
                            )
                        )
                    }
                }
                return
            }
        }

        android.util.Log.d("WidgetDebug", "SchoolInfo result: $schoolInfo")
        provideContent {
            if (schoolInfo != null) {
                android.util.Log.d("WidgetDebug", "Displaying widget content for: ${schoolInfo.childName}")
                OssiningSchoolTodayWidgetContent(schoolInfo)
            } else {
                android.util.Log.d("WidgetDebug", "SchoolInfo is null, showing 'No data received'")
                Column(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(parseColor(profile.gradientStart))
                        .padding(16.dp)
                ) {
                    Text(
                        text = "No data received",
                        style = TextStyle(
                            color = ColorProvider(parseColor(profile.textColor)),
                            fontWeight = FontWeight.Bold,
                        )
                    )
                    Spacer(modifier = GlanceModifier.height(4.dp))
                    Text(
                        text = "Please check your configuration",
                        style = TextStyle(
                            color = ColorProvider(parseColor(profile.textColor)),
                        )
                    )
                }
            }
        }
    }

    override suspend fun onDelete(context: Context, glanceId: GlanceId) {
        super.onDelete(context, glanceId)
        val manager = GlanceAppWidgetManager(context)
        val widgetId = manager.getAppWidgetId(glanceId)
        context.dataStore.edit {
            it.remove(stringPreferencesKey("widget_config_$widgetId"))
        }
    }

    private fun parseColor(colorString: String?): Color {
        if (colorString == null) return Color(0xFF7B2D35)
        return try {
            Color(android.graphics.Color.parseColor(colorString))
        } catch (e: Exception) {
            android.util.Log.e("WidgetDebug", "Error parsing color: $colorString", e)
            Color(0xFF7B2D35)
        }
    }

    @Composable
    private fun OssiningSchoolTodayWidgetContent(schoolInfo: SchoolInfo) {
        val bgColor = parseColor(schoolInfo.gradientStart)
        val textColorValue = parseColor(schoolInfo.textColor)
        
        android.util.Log.d("WidgetDebug", "Rendering widget content")
        android.util.Log.d("WidgetDebug", "Breakfast items count: ${schoolInfo.breakfastItems.size}")
        android.util.Log.d("WidgetDebug", "Lunch items count: ${schoolInfo.lunchItems.size}")
        android.util.Log.d("WidgetDebug", "Lunch items: ${schoolInfo.lunchItems}")
        
        // Determine if we need compact mode (both breakfast and lunch)
        val compactMode = schoolInfo.breakfastItems.isNotEmpty() && schoolInfo.lunchItems.isNotEmpty()
        val headerSpacing = if (compactMode) 6.dp else 8.dp
        val sectionSpacing = if (compactMode) 8.dp else 12.dp
        val widgetPadding = if (compactMode) 12.dp else 16.dp
        
        android.util.Log.d("WidgetDebug", "Compact mode: $compactMode")
        
        // Create click action based on whether we have an originalUrl
        val clickAction = if (!schoolInfo.originalUrl.isNullOrBlank()) {
            actionStartActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(schoolInfo.originalUrl))
            )
        } else {
            actionRunCallback<RefreshAction>()
        }
        
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(bgColor)
                .padding(widgetPadding)
                .clickable(clickAction)
        ) {
            // Header with student name and school
            Text(
                text = "${schoolInfo.childName} • ${schoolInfo.school}",
                style = TextStyle(
                    color = ColorProvider(textColorValue),
                    fontWeight = FontWeight.Bold
                )
            )
            
            Spacer(modifier = GlanceModifier.height(headerSpacing))
            
            // School day and specials info
            if (schoolInfo.schedule != "No School Today") {
                Text(
                    text = schoolInfo.schedule + if (schoolInfo.periodTime.isNotEmpty()) " • ${schoolInfo.periodTime}" else "",
                    style = TextStyle(
                        color = ColorProvider(textColorValue),
                    )
                )
                
                Spacer(modifier = GlanceModifier.height(sectionSpacing))
                
                // Breakfast section
                if (schoolInfo.breakfastItems.isNotEmpty()) {
                    Text(
                        text = schoolInfo.breakfastLabel,
                        style = TextStyle(
                            color = ColorProvider(textColorValue),
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = schoolInfo.breakfastItems.joinToString(", "),
                        style = TextStyle(
                            color = ColorProvider(textColorValue)
                        )
                    )
                }
                
                // Lunch section
                if (schoolInfo.lunchItems.isNotEmpty()) {
                    if (schoolInfo.breakfastItems.isNotEmpty()) {
                        Spacer(modifier = GlanceModifier.height(sectionSpacing))
                    }
                    Text(
                        text = schoolInfo.lunchLabel,
                        style = TextStyle(
                            color = ColorProvider(textColorValue),
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = schoolInfo.lunchItems.joinToString(", "),
                        style = TextStyle(
                            color = ColorProvider(textColorValue)
                        )
                    )
                }
            } else {
                Text(
                    text = schoolInfo.noSchoolLabel,
                    style = TextStyle(
                        color = ColorProvider(textColorValue),
                    )
                )
            }
        }
    }
}

class RefreshAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        OssiningSchoolTodayWidget().update(context, glanceId)
    }
}
