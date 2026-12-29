package com.efm.filemanager.ui.nav

import androidx.annotation.DrawableRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.graphics.vector.ImageVector
import com.efm.filemanager.R

/**
 * A drawer destination's icon: either a plain Material [Vector], or a [Glyph] -- one of the FilOS
 * brand kit's six feature glyphs, for the destinations that have a matching one.
 */
sealed interface DestinationIcon {
    data class Vector(
        val icon: ImageVector,
    ) : DestinationIcon

    data class Glyph(
        @DrawableRes val id: Int,
    ) : DestinationIcon
}

/** The drawer's entries grow one at a time as each owning phase lands (see docs/PLAN.md's "Navigation & toolbar conventions"). */
enum class EfmDestination(
    val route: String,
    val labelRes: Int,
    val icon: DestinationIcon,
) {
    // Phase 19's final slice: now the app's start destination, so it leads the drawer too --
    // the drawer's own top-to-bottom order always matches what a cold start lands on first.
    Dashboard("dashboard", R.string.nav_dashboard, DestinationIcon.Vector(Icons.Filled.Dashboard)),

    Browse("browse", R.string.nav_browse, DestinationIcon.Glyph(R.drawable.ic_glyph_folder)),
    Duplicates("duplicates", R.string.nav_duplicates, DestinationIcon.Glyph(R.drawable.ic_glyph_duplicates)),
    Favorites("favorites", R.string.nav_favorites, DestinationIcon.Vector(Icons.Filled.Star)),
    Insights("insights", R.string.nav_insights, DestinationIcon.Vector(Icons.Filled.Insights)),
    Statistics("statistics", R.string.nav_statistics, DestinationIcon.Glyph(R.drawable.ic_glyph_stats)),
    Vault("vault", R.string.nav_vault, DestinationIcon.Glyph(R.drawable.ic_glyph_vault)),
    Trash("trash", R.string.nav_trash, DestinationIcon.Vector(Icons.Filled.RestoreFromTrash)),
    Logs("logs", R.string.nav_logs, DestinationIcon.Vector(Icons.Filled.ReceiptLong)),
    Audit("audit", R.string.nav_audit, DestinationIcon.Vector(Icons.Filled.History)),
    Settings("settings", R.string.nav_settings, DestinationIcon.Vector(Icons.Filled.Settings)),
}
