package com.efm.filemanager.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.view.View
import android.widget.RemoteViews
import com.efm.filemanager.R
import com.efm.filemanager.domain.model.FileEntry
import com.efm.filemanager.ui.nav.EfmDestination
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private val ROW_IDS = intArrayOf(R.id.widget_recent_file_0, R.id.widget_recent_file_1, R.id.widget_recent_file_2)

/**
 * Up to [ROW_IDS]'s own 3 most-recently-modified files across every granted tree -- plain rows,
 * not a scrollable `RemoteViewsService` collection, to keep this widget's first version simple.
 */
class RecentFilesWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val files = widgetEntryPoint(context).statisticsRepository().computeStorageStats().recentlyModifiedFiles
                appWidgetIds.forEach { id -> updateOne(context, appWidgetManager, id, files) }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun updateOne(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        files: List<FileEntry>,
    ) {
        val views = RemoteViews(context.packageName, R.layout.widget_recent_files)
        ROW_IDS.forEachIndexed { index, rowId ->
            val file = files.getOrNull(index)
            views.setViewVisibility(rowId, if (file != null) View.VISIBLE else View.GONE)
            if (file != null) views.setTextViewText(rowId, file.name)
        }
        val pendingIntent = openAppPendingIntent(context, EfmDestination.Statistics.route, appWidgetId)
        views.setOnClickPendingIntent(R.id.widget_recent_files_root, pendingIntent)
        manager.updateAppWidget(appWidgetId, views)
    }
}
