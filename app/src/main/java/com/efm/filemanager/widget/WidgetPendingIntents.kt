package com.efm.filemanager.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.efm.filemanager.MainActivity
import com.efm.filemanager.data.insights.EXTRA_OPEN_DESTINATION

/** A tap-to-open-this-screen action, reusing the exact mechanism Phase 17's daily-insights notification already established. */
internal fun openAppPendingIntent(
    context: Context,
    destinationRoute: String?,
    requestCode: Int,
): PendingIntent {
    val intent =
        Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (destinationRoute != null) putExtra(EXTRA_OPEN_DESTINATION, destinationRoute)
        }
    return PendingIntent.getActivity(context, requestCode, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
}
