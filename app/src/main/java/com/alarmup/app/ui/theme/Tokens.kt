package com.alarmup.app.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object Space {
    val tiny = 4.dp
    val small = 8.dp
    val medium = 12.dp
    val normal = 16.dp
    val large = 24.dp
    val extra = 32.dp
}

object Size {
    val wide = 600.dp
    val landscape = 520.dp
    val cardPadding = 20.dp
    val touch = 48.dp
    val active = 72.dp
    val stop = 88.dp
    val icon = 24.dp
    val hero = 32.dp
    val illustration = 96.dp
    val sheet = 640.dp
    val pill = RoundedCornerShape(50)
}

val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(40.dp),
)
val AppType = Typography()
val ClockStyle = AppType.displayLarge.copy(fontSize = 56.sp, lineHeight = 64.sp, fontWeight = FontWeight.SemiBold)
fun <T> softSpring() = spring<T>(stiffness = Spring.StiffnessMediumLow)
