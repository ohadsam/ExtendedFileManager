package com.efm.filemanager.tile

import android.content.Context
import com.efm.filemanager.data.statistics.DeviceStorageRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

/**
 * `TileService` is a plain system-instantiated `Service`, not reached via any of the usual
 * Hilt-injected entry points -- same reasoning as `widget/WidgetEntryPoint.kt`'s own doc comment
 * for `AppWidgetProvider`, and the same fix: Hilt's own documented manual-entry-point escape hatch.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface TileEntryPoint {
    fun deviceStorageRepository(): DeviceStorageRepository
}

internal fun tileEntryPoint(context: Context): TileEntryPoint =
    EntryPointAccessors.fromApplication(context.applicationContext, TileEntryPoint::class.java)
