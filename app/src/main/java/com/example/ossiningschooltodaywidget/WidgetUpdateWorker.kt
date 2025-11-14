package com.example.ossiningschooltodaywidget

import android.content.Context
import android.util.Log
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class WidgetUpdateWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            val widgetId = inputData.getInt("widgetId", -1)
            Log.d("WidgetUpdateWorker", "Updating widget $widgetId")
            
            if (widgetId != -1) {
                val glanceAppWidgetManager = GlanceAppWidgetManager(applicationContext)
                val glanceId = glanceAppWidgetManager.getGlanceIdBy(widgetId)
                
                // Update the widget
                OssiningSchoolTodayWidget().update(applicationContext, glanceId)
                Log.d("WidgetUpdateWorker", "Widget update completed for $widgetId")
                
                Result.success()
            } else {
                Log.e("WidgetUpdateWorker", "Invalid widget ID")
                Result.failure()
            }
        } catch (e: Exception) {
            Log.e("WidgetUpdateWorker", "Error updating widget", e)
            Result.failure()
        }
    }
}
