package com.example.ossiningschooltodaywidget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.lifecycle.lifecycleScope
import com.example.ossiningschooltodaywidget.data.dataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.first

class OssiningSchoolTodayWidgetConfigureActivity : ComponentActivity() {

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private lateinit var appWidgetText: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d("ConfigDebug", "Configuration activity started")
        
        setContentView(R.layout.activity_ossining_school_today_widget_configure)

        setResult(RESULT_CANCELED)

        appWidgetText = findViewById(R.id.appwidget_text)
        findViewById<Button>(R.id.add_button).setOnClickListener {
            val context = this@OssiningSchoolTodayWidgetConfigureActivity
            val widgetText = appWidgetText.text.toString().trim()

            // Validate URL
            if (widgetText.isEmpty()) {
                Toast.makeText(context, "Please enter a URL", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (!widgetText.startsWith("http://") && !widgetText.startsWith("https://")) {
                Toast.makeText(context, "URL must start with http:// or https://", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            Toast.makeText(context, "Saving configuration...", Toast.LENGTH_SHORT).show()

            Log.d("ConfigDebug", "Starting configuration for widget ID: $appWidgetId")
            Log.d("ConfigDebug", "URL to save: $widgetText")

            // Launch a coroutine to do the work in the background
            lifecycleScope.launch(Dispatchers.IO) {
                try {
                    Log.d("ConfigDebug", "About to save to DataStore...")
                    
                    // Save the URL
                    context.dataStore.edit {
                        val key = stringPreferencesKey("widget_url_$appWidgetId")
                        Log.d("ConfigDebug", "Saving with key: widget_url_$appWidgetId")
                        it[key] = widgetText
                    }
                    
                    Log.d("ConfigDebug", "DataStore save completed")
                    
                    // Verify it was saved
                    val savedUrl = context.dataStore.data.first()[stringPreferencesKey("widget_url_$appWidgetId")]
                    Log.d("ConfigDebug", "Verification: saved URL = $savedUrl")

                    // Manually trigger the first update for the widget
                    Log.d("ConfigDebug", "Triggering widget update...")
                    val glanceAppWidgetManager = GlanceAppWidgetManager(context)
                    val glanceId = glanceAppWidgetManager.getGlanceIdBy(appWidgetId)
                    OssiningSchoolTodayWidget().update(context, glanceId)
                    Log.d("ConfigDebug", "Widget update completed")

                    // Switch back to the main thread to finish the activity
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "Widget configured successfully!", Toast.LENGTH_SHORT).show()
                        val resultValue = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                        setResult(RESULT_OK, resultValue)
                        Log.d("ConfigDebug", "Finishing activity with RESULT_OK")
                        finish()
                    }
                } catch (e: Exception) {
                    Log.e("ConfigDebug", "Error during configuration", e)
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            }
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
