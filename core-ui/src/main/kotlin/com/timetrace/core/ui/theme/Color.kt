package com.timetrace.core.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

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
val NoteColorMarksLight = listOf(
    Color(0x00000000),
    Color(0xFFC96868),
    Color(0xFFD48858),
    Color(0xFFC9A64B),
    Color(0xFF5D9E7A),
    Color(0xFF5E88B8),
    Color(0xFF8B73B8)
)

val NoteColorMarksDark = listOf(
    Color(0x00000000),
    Color(0xFFE89898),
    Color(0xFFF0B082),
    Color(0xFFE8CC7A),
    Color(0xFF8AC9A4),
    Color(0xFF8FB8E3),
    Color(0xFFBBA4E6)
)

val NoteColorMarks = NoteColorMarksLight

val NoteColorCustomSwatches: List<Int> = listOf(
    0xFFCA849D.toInt(), // 蔷薇粉
    0xFFAD725E.toInt(), // 陶土棕
    0xFFC7AA86.toInt(), // 奶茶米
    0xFF92985F.toInt(), // 橄榄青
    0xFF8EBEAD.toInt(), // 薄荷雾
    0xFF509B9E.toInt(), // 湖水青
    0xFF637FAE.toInt(), // 钴雾蓝
    0xFF686B99.toInt(), // 暮云靛
    0xFF985F86.toInt(), // 梅子紫
    0xFF998DA6.toInt(), // 烟灰紫
    0xFF746B66.toInt(), // 暖炭灰
    0xFF426568.toInt()  // 墨青
)

@Composable
fun resolveNoteColorPreset(index: Int): Color {
    if (index !in 1..6) return Color.Transparent
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.35f
    val base = if (dark) NoteColorMarksDark[index] else NoteColorMarksLight[index]
    return lerp(base, LocalThemeAccent.current, 0.06f)
}

@Composable
fun resolveNoteColorMark(raw: Int): Color = when {
    raw in 1..6 -> resolveNoteColorPreset(raw)
    ((raw ushr 24) and 0xFF) == 0xFF -> Color(raw)
    else -> Color.Transparent
}

/** Todo importance: normal / important / urgent. */
val PriorityNormal = Color(0xFF7C8785)
val PriorityImportant = Color(0xFFE8A33D)
val PriorityUrgent = Color(0xFFE05252)
// ---- Material 3 container roles ----------------------------------------------
// Material 3 paints dialogs, sheets, filled cards and navigation bars from the
// surfaceContainer* family. Leaving them unset does not mean "same as surface": the
// lightColorScheme()/darkColorScheme() defaults are the baseline purple-greys, which
// sat visibly off-brand next to the teal surfaces above. These keep the family neutral
// so the branded tier and the wallpaper-tinted one both land on the brand hue.
val LightSurfaceBright = Color(0xFFF9FCFB)
val LightSurfaceDim = Color(0xFFD8E2E0)
val LightSurfaceContainerLowest = Color(0xFFFFFFFF)
val LightSurfaceContainerLow = Color(0xFFF0F7F5)
val LightSurfaceContainer = Color(0xFFEAF2F0)
val LightSurfaceContainerHigh = Color(0xFFE4ECEA)
val LightSurfaceContainerHighest = Color(0xFFDEE7E5)
val LightInverseSurface = Color(0xFF2B3231)
val LightInverseOnSurface = Color(0xFFECF2F0)
val LightOutlineVariant = Color(0xFFC0C9C7)

val DarkSurfaceBright = Color(0xFF343B3A)
val DarkSurfaceDim = Color(0xFF0E1514)
val DarkSurfaceContainerLowest = Color(0xFF080F0E)
val DarkSurfaceContainerLow = Color(0xFF151C1B)
val DarkSurfaceContainer = Color(0xFF19201F)
val DarkSurfaceContainerHigh = Color(0xFF232A29)
val DarkSurfaceContainerHighest = Color(0xFF2E3534)
val DarkInverseSurface = Color(0xFFDDE4E2)
val DarkInverseOnSurface = Color(0xFF2B3231)
val DarkOutlineVariant = Color(0xFF3F4947)

/** Ink for the 简约 tier: black in light mode, paper-white in dark. */
val MinimalInk = Color(0xFF111111)
