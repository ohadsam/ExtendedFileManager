package com.efm.filemanager.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.efm.filemanager.R
import com.efm.filemanager.domain.model.StorageStats
import com.efm.filemanager.ui.feature.browse.formatFileSize
import com.efm.filemanager.ui.nav.EfmDestination
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Storage-at-a-glance home-screen widget, the first of Phase 19's originally-speced
 * `AppWidgetProvider` family. Reuses [StatisticsRepository.computeStorageStats]'s own
 * changeVersion-throttled cache (see that function's own doc) -- safe to call on every periodic
 * update without re-walking every granted tree each time.
 */
class StorageWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val stats = widgetEntryPoint(context).statisticsRepository().computeStorageStats()
                appWidgetIds.forEach { id -> updateOne(context, appWidgetManager, id, stats) }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun updateOne(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        stats: StorageStats,
    ) {
        val views = RemoteViews(context.packageName, R.layout.widget_storage)
        views.setTextViewText(R.id.widget_storage_size, formatFileSize(stats.totalSize))
        views.setTextViewText(R.id.widget_storage_count, context.getString(R.string.statistics_file_count, stats.totalFileCount))
        val pendingIntent = openAppPendingIntent(context, EfmDestination.Statistics.route, appWidgetId)
        views.setOnClickPendingIntent(R.id.widget_storage_root, pendingIntent)
        manager.updateAppWidget(appWidgetId, views)
    }
}
