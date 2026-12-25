package com.draxilmotion.liftarm.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class LiftColors(
    val isDark: Boolean,

    val bg: Color,

    val card: Color,

    val card2: Color,

    val text: Color,

    val muted: Color,

    val rim: Color,

    val glass: Color,
    val glassRim: Color,

    val picturePlate: Color,

    val scrim: Color,
    val error: Color,
    val connected: Color,

    val onAccent: Color
)

val DarkLiftColors = LiftColors(
    isDark = true,
    bg = Color(0xFF121316),
    card = Color(0xFF1C1E22),
    card2 = Color(0xFF25282D),
    text = Color(0xFFF2F3F5),
    muted = Color(0xFF9BA1AB),
    rim = Color(0x14FFFFFF),
    glass = Color(0xC725282D),
    glassRim = Color(0x24FFFFFF),
    picturePlate = Color(0xFFE3E4E8),
    scrim = Color(0x99000000),
    error = Color(0xFFFF453A),
    connected = Color(0xFF3DDC97),
    onAccent = Color(0xFF121316)
)

val LightLiftColors = LiftColors(
    isDark = false,
    bg = Color(0xFFF4F5F7),
    card = Color(0xFFFFFFFF),
    card2 = Color(0xFFECEEF1),
    text = Color(0xFF16181C),
    muted = Color(0xFF69707B),
    rim = Color(0x1416181C),
    glass = Color(0xC7FFFFFF),
    glassRim = Color(0x2016181C),
    picturePlate = Color(0xFFD9DCE1),
    scrim = Color(0x5216181C),
    error = Color(0xFFD92D20),
    connected = Color(0xFF13955F),
    onAccent = Color(0xFF121316)
)

enum class LiftSection(val fill: Color, val inkDark: Color, val inkLight: Color) {
    Home(Color(0xFFF5C400), Color(0xFFF5C400), Color(0xFF9A7B00)),
    Collection(Color(0xFFFF6FA3), Color(0xFFFF6FA3), Color(0xFFD23A74)),
    Tools(Color(0xFF2DD4BF), Color(0xFF2DD4BF), Color(0xFF0E8F82)),
    Projects(Color(0xFFA78BFA), Color(0xFFA78BFA), Color(0xFF6D4FD8)),
    Rc(Color(0xFF4DA3FF), Color(0xFF4DA3FF), Color(0xFF1A6FD1));

    fun ink(dark: Boolean): Color = if (dark) inkDark else inkLight
}

val LiftYellow = Color(0xFFF5C400)
