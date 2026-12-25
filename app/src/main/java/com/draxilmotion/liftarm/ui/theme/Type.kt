package com.draxilmotion.liftarm.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.draxilmotion.liftarm.R

val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold)
)

val SpaceGrotesk = FontFamily(
    Font(R.font.space_grotesk_medium, FontWeight.Medium),
    Font(R.font.space_grotesk_bold, FontWeight.Bold)
)

@Immutable
data class LiftType(

    val title: TextStyle,

    val screenTitle: TextStyle,

    val heading: TextStyle,

    val number: TextStyle,
    val body: TextStyle,
    val bodySmall: TextStyle,
    val caption: TextStyle,

    val label: TextStyle,
    val button: TextStyle
)

fun liftType(scale: Float): LiftType {
    fun s(v: Float): TextUnit = (v * scale).sp
    return LiftType(
        title = TextStyle(fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = s(30f), letterSpacing = (-0.5).sp),
        screenTitle = TextStyle(fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = s(24f)),
        heading = TextStyle(fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = s(20f)),
        number = TextStyle(fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = s(22f)),
        body = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = s(16f), lineHeight = s(22f)),
        bodySmall = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = s(14f), lineHeight = s(20f)),
        caption = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = s(13f), lineHeight = s(18f)),
        label = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = s(11f), letterSpacing = 1.sp),
        button = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = s(15f))
    )
}

val Typography = Typography().let { t ->
    Typography(
        displayLarge = t.displayLarge.copy(fontFamily = SpaceGrotesk),
        displayMedium = t.displayMedium.copy(fontFamily = SpaceGrotesk),
        displaySmall = t.displaySmall.copy(fontFamily = SpaceGrotesk),
        headlineLarge = t.headlineLarge.copy(fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold),
        headlineMedium = t.headlineMedium.copy(fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold),
        headlineSmall = t.headlineSmall.copy(fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold),
        titleLarge = t.titleLarge.copy(fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold),
        titleMedium = t.titleMedium.copy(fontFamily = Inter),
        titleSmall = t.titleSmall.copy(fontFamily = Inter),
        bodyLarge = t.bodyLarge.copy(fontFamily = Inter),
        bodyMedium = t.bodyMedium.copy(fontFamily = Inter),
        bodySmall = t.bodySmall.copy(fontFamily = Inter),
        labelLarge = t.labelLarge.copy(fontFamily = Inter),
        labelMedium = t.labelMedium.copy(fontFamily = Inter),
        labelSmall = t.labelSmall.copy(fontFamily = Inter)
    )
}
