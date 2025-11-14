package com.example.ossiningschooltodaywidget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.ComponentName
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json
import com.example.ossiningschooltodaywidget.data.Profile
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Data
import java.util.concurrent.TimeUnit

class OssiningSchoolTodayWidgetConfigureActivitySimple : ComponentActivity() {

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private lateinit var appWidgetText: EditText
    private lateinit var prefs: SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d("ConfigDebug", "Configuration activity started")
        
        setContentView(R.layout.activity_ossining_school_today_widget_configure)
        setResult(RESULT_CANCELED)

        // Use SharedPreferences instead of DataStore for testing
        prefs = getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)

        appWidgetText = findViewById(R.id.appwidget_text)
        
        findViewById<Button>(R.id.add_button).setOnClickListener {
            val jsonText = appWidgetText.text.toString().trim()

            // Validate JSON
            if (jsonText.isEmpty()) {
                Toast.makeText(this, R.string.config_error_empty, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Try to parse the JSON to validate it
            val profile = try {
                Json { ignoreUnknownKeys = true }.decodeFromString<Profile>(jsonText)
            } catch (e: Exception) {
                Toast.makeText(this, getString(R.string.config_error_invalid, e.message), Toast.LENGTH_LONG).show()
                Log.e("ConfigDebug", "JSON parsing error", e)
                return@setOnClickListener
            }

            Toast.makeText(this, getString(R.string.config_saving, profile.studentName), Toast.LENGTH_SHORT).show()
            Log.d("ConfigDebug", "Starting configuration for widget ID: $appWidgetId")
            Log.d("ConfigDebug", "Profile: ${profile.studentName} at ${profile.school}")

            // Save to SharedPreferences immediately
            val key = "widget_config_$appWidgetId"
            val success = prefs.edit().putString(key, jsonText).commit()
            Log.d("ConfigDebug", "Saved to SharedPreferences with key: $key, success: $success")

            // Verify it was saved
            val savedConfig = prefs.getString(key, null)
            Log.d("ConfigDebug", "Verification: saved config length = ${savedConfig?.length}")
            
            if (savedConfig == null) {
                Toast.makeText(this, "Error: Failed to save configuration", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }
            
            // Set loading state
            OssiningSchoolTodayWidget.setLoading(appWidgetId, true)
            
            // Schedule a delayed widget update using WorkManager
            val inputData = Data.Builder()
                .putInt("widgetId", appWidgetId)
                .build()
            
            val updateWorkRequest = OneTimeWorkRequestBuilder<WidgetUpdateWorker>()
                .setInputData(inputData)
                .setInitialDelay(1, TimeUnit.SECONDS)
                .build()
            
            WorkManager.getInstance(this).enqueue(updateWorkRequest)
            Log.d("ConfigDebug", "Scheduled widget update worker for $appWidgetId")
            
            // Close the configuration screen
            val resultValue = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            setResult(RESULT_OK, resultValue)
            Toast.makeText(this, R.string.config_success, Toast.LENGTH_SHORT).show()
            finish()
        }

        val intent = intent
        val extras = intent.extras
        if (extras != null) {
            appWidgetId = extras.getInt(
                AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        }

        Log.d("ConfigDebug", "Widget ID from intent: $appWidgetId")

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            Log.e("ConfigDebug", "Invalid widget ID, finishing activity")
            finish()
            return
        }
        
        Log.d("ConfigDebug", "Configuration activity setup complete")
    }
}