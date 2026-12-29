package com.efm.filemanager.ui.theme

import androidx.compose.ui.graphics.Color

// Core Material color-scheme roles (see Theme.kt) -- these come from the FilOS brand kit's
// palette.md, generated alongside the app icon/logo/illustrations.
val Primary40 = Color(0xFF2E5C8A)
val Primary80 = Color(0xFF7DAFC9)
val Secondary40 = Color(0xFF54607C)
val Secondary80 = Color(0xFFBCC7E6)
val Tertiary40 = Color(0xFF087F82)
val Error40 = Color(0xFFBA1A1A)
val Error80 = Color(0xFFFFB4AB)
val LightBackground = Color(0xFFF4F8FC)
val LightSurface = Color(0xFFFFFFFF)
val LightInk = Color(0xFF182C3E)
val LightOutline = Color(0xFF315F87)
val DarkBackground = Color(0xFF112537)
val DarkSurface = Color(0xFF20364B)
val DarkInk = Color(0xFFE8F4FC)
val DarkOutline = Color(0xFF739ABC)

// Decorative-only accents from the same palette -- not official Material color-scheme roles, so
// not wired into Theme.kt's ColorScheme, but available for screens that want to echo the brand
// kit directly (e.g. a favorites star, a vault-related accent) the same way the new illustrations
// and glyphs already use them.
val PrimaryDeep = Color(0xFF183952)
val AccentMint = Color(0xFF8EE3D2)
val HighlightFavorites = Color(0xFFE8B86A)
val LightSoftSurface = Color(0xFFDDEDF6)
val LightDecorativeBlue = Color(0xFFA9CFE5)
val DarkElevatedSurface = Color(0xFF29445C)
