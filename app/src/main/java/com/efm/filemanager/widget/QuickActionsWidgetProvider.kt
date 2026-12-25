package com.efm.filemanager.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.efm.filemanager.R
import com.efm.filemanager.ui.nav.EfmDestination

private const val SEARCH_ROUTE = "search"

/**
 * Three one-tap shortcuts to the screens people jump to most -- the home-screen mirror of
 * `res/xml/shortcuts.xml`'s static launcher shortcuts. No data to fetch, so no `goAsync` needed.
 */
class QuickActionsWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        appWidgetIds.forEach { id -> updateOne(context, appWidgetManager, id) }
    }

    private fun updateOne(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
    ) {
        val views = RemoteViews(context.packageName, R.layout.widget_quick_actions)
        views.setOnClickPendingIntent(
            R.id.widget_action_favorites,
            openAppPendingIntent(context, EfmDestination.Favorites.route, appWidgetId * 10 + 1),
        )
        views.setOnClickPendingIntent(
            R.id.widget_action_duplicates,
            openAppPendingIntent(context, EfmDestination.Duplicates.route, appWidgetId * 10 + 2),
        )
        views.setOnClickPendingIntent(
            R.id.widget_action_search,
            openAppPendingIntent(context, SEARCH_ROUTE, appWidgetId * 10 + 3),
        )
        manager.updateAppWidget(appWidgetId, views)
    }
}
