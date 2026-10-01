package com.timetrace.core.ui.theme

import androidx.compose.ui.graphics.Color

// ---- Brand palette -----------------------------------------------------------
// Calm teal, because the app is about steady accumulation rather than urgency.
val TealPrimary = Color(0xFF2F6F6B)
val TealOnPrimary = Color(0xFFFFFFFF)
val TealPrimaryContainer = Color(0xFFB6E7E2)
val TealOnPrimaryContainer = Color(0xFF00201E)

val SandSecondary = Color(0xFF4A6360)
val SandOnSecondary = Color(0xFFFFFFFF)
val SandSecondaryContainer = Color(0xFFCCE8E4)
val SandOnSecondaryContainer = Color(0xFF05201D)

val AmberTertiary = Color(0xFF7A5900)
val AmberOnTertiary = Color(0xFFFFFFFF)
val AmberTertiaryContainer = Color(0xFFFFDF9B)
val AmberOnTertiaryContainer = Color(0xFF261A00)

val LightBackground = Color(0xFFF6FBF9)
val LightOnBackground = Color(0xFF161D1C)
val LightSurface = Color(0xFFF6FBF9)
val LightOnSurface = Color(0xFF161D1C)
val LightSurfaceVariant = Color(0xFFDAE5E2)
val LightOnSurfaceVariant = Color(0xFF3F4947)
val LightOutline = Color(0xFF6F7977)

val DarkPrimary = Color(0xFF9BD1CC)
val DarkOnPrimary = Color(0xFF003733)
val DarkPrimaryContainer = Color(0xFF12514D)
val DarkOnPrimaryContainer = Color(0xFFB6E7E2)

val DarkSecondary = Color(0xFFB0CCC8)
val DarkOnSecondary = Color(0xFF1B3532)
val DarkSecondaryContainer = Color(0xFF324B48)
val DarkOnSecondaryContainer = Color(0xFFCCE8E4)

val DarkTertiary = Color(0xFFEFC048)
val DarkOnTertiary = Color(0xFF3F2E00)
val DarkTertiaryContainer = Color(0xFF5C4300)
val DarkOnTertiaryContainer = Color(0xFFFFDF9B)

val DarkBackground = Color(0xFF0E1514)
val DarkOnBackground = Color(0xFFDDE4E2)
val DarkSurface = Color(0xFF0E1514)
val DarkOnSurface = Color(0xFFDDE4E2)
val DarkSurfaceVariant = Color(0xFF3F4947)
val DarkOnSurfaceVariant = Color(0xFFBEC9C6)
val DarkOutline = Color(0xFF899390)

val ErrorRed = Color(0xFFBA1A1A)
val ErrorOnRed = Color(0xFFFFFFFF)
val ErrorContainer = Color(0xFFFFDAD6)
val OnErrorContainer = Color(0xFF410002)
val DarkErrorRed = Color(0xFFFFB4AB)
val DarkOnError = Color(0xFF690005)
val DarkErrorContainer = Color(0xFF93000A)
val DarkOnErrorContainer = Color(0xFFFFDAD6)

// ---- Semantic colours used by feature modules --------------------------------

/** Memo colour marks (index matches NoteColor in core-data). */
val NoteColorMarks = listOf(
    Color(0x00000000), // NONE
    Color(0xFFE05252), // RED
    Color(0xFFE8843C), // ORANGE
    Color(0xFFE5B93C), // YELLOW
    Color(0xFF3FA46A), // GREEN
    Color(0xFF3D7BD9), // BLUE
    Color(0xFF8B5CD6)  // PURPLE
)

/** Todo importance: normal / important / urgent. */
val PriorityNormal = Color(0xFF7C8785)
val PriorityImportant = Color(0xFFE8A33D)
val PriorityUrgent = Color(0xFFE05252)
