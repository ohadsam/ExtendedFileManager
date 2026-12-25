package com.efm.filemanager.widget

import android.content.Context
import com.efm.filemanager.data.statistics.StatisticsRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

/**
 * `AppWidgetProvider` is a plain `BroadcastReceiver`, not one of the Android component types
 * Hilt's `@AndroidEntryPoint` field injection supports -- this is Hilt's own documented way to
 * reach a binding from a component it doesn't directly inject into, same idea as a `WorkManager`
 * `Worker` that needs a dependency outside its own constructor.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface WidgetEntryPoint {
    fun statisticsRepository(): StatisticsRepository
}

internal fun widgetEntryPoint(context: Context): WidgetEntryPoint =
    EntryPointAccessors.fromApplication(context.applicationContext, WidgetEntryPoint::class.java)
