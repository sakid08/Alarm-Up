package com.alarmup.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.alarmup.app.domain.model.Accent

private data class Tones(val strong: Color, val pale: Color, val soft: Color, val deep: Color)

private fun Accent.tones() = when (this) {
    Accent.BLUE -> Tones(Color(0xFF1854AC), Color(0xFFD8E6FF), Color(0xFFAEC9FF), Color(0xFF003478))
    Accent.PURPLE -> Tones(Color(0xFF7041A1), Color(0xFFEFDBFF), Color(0xFFDCB8FF), Color(0xFF482071))
    Accent.LIME -> Tones(Color(0xFF486500), Color(0xFFD4F784), Color(0xFFAED655), Color(0xFF2D4400))
    Accent.TEAL -> Tones(Color(0xFF006960), Color(0xFF90F5E6), Color(0xFF74D9CD), Color(0xFF003E38))
    Accent.ORANGE -> Tones(Color(0xFF984700), Color(0xFFFFDBC4), Color(0xFFFFB783), Color(0xFF572700))
    Accent.PINK -> Tones(Color(0xFFA02861), Color(0xFFFFD9E6), Color(0xFFFFB0D0), Color(0xFF620035))
    Accent.RED -> Tones(Color(0xFFB32532), Color(0xFFFFDADD), Color(0xFFFFB2B9), Color(0xFF690016))
    Accent.INDIGO -> Tones(Color(0xFF474DAF), Color(0xFFE1E0FF), Color(0xFFC1C1FF), Color(0xFF242880))
}

fun alarmColors(dark: Boolean, accent: Accent): ColorScheme {
    val tones = accent.tones()
    val base = if (dark) darkColorScheme() else lightColorScheme()
    val ink = Color(0xFF12131A)
    val foreground = if (dark) ink else Color.White
    val containerInk = if (dark) Color.White else ink
    val primary = if (dark) tones.soft else tones.strong
    val container = if (dark) tones.deep else tones.pale
    val neutral = if (dark) Color(0xFF16161D) else Color(0xFFFCFAFF)
    val surface = androidx.compose.ui.graphics.lerp(neutral, container, 0.08f)
    val complementary = if (accent == Accent.TEAL) Accent.PURPLE.tones() else Accent.TEAL.tones()
    return base.copy(
        primary = primary, onPrimary = foreground,
        primaryContainer = container, onPrimaryContainer = containerInk,
        secondary = androidx.compose.ui.graphics.lerp(primary, containerInk, 0.25f),
        onSecondary = foreground,
        secondaryContainer = androidx.compose.ui.graphics.lerp(container, surface, 0.38f),
        onSecondaryContainer = containerInk,
        tertiary = if (dark) complementary.soft else complementary.strong,
        onTertiary = foreground,
        tertiaryContainer = if (dark) complementary.deep else complementary.pale,
        onTertiaryContainer = containerInk,
        surface = surface, background = surface, surfaceTint = primary,
        inversePrimary = if (dark) tones.strong else tones.soft,
    )
}

@Composable
fun AlarmUpTheme(
    dark: Boolean = isSystemInDarkTheme(),
    accent: Accent = if (dark) Accent.PURPLE else Accent.BLUE,
    content: @Composable () -> Unit,
) {
    MaterialTheme(colorScheme = alarmColors(dark, accent), shapes = AppShapes, typography = AppType, content = content)
}
