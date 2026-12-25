package com.draxilmotion.liftarm.ui.design

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

object LiftIcons {
    private fun icon(name: String, vararg paths: String): ImageVector {
        val b = ImageVector.Builder(name = name, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        for (d in paths) {
            b.addPath(pathData = addPathNodes(d), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
        }
        return b.build()
    }

    val Angle: ImageVector by lazy { icon("Angle", "M4 20h16L4 6z", "M4 15a5 5 0 0 1 4.5 5") }
    val Back: ImageVector by lazy { icon("Back", "M15 5l-7 7 7 7") }
    val Battery: ImageVector by lazy { icon("Battery", "M5 7h12a2 2 0 0 1 2 2v6a2 2 0 0 1 -2 2h-12a2 2 0 0 1 -2 -2v-6a2 2 0 0 1 2 -2z", "M21 10.5v3M6 10v4M9 10v4M12 10v4") }
    val Bolt: ImageVector by lazy { icon("Bolt", "M13 3L5 13h6l-1 8 8-10h-6z") }
    val Book: ImageVector by lazy { icon("Book", "M4 5a2 2 0 0 1 2-2h13v16H6a2 2 0 0 0-2 2z", "M4 19V5") }
    val Bt: ImageVector by lazy { icon("Bt", "M7 7l10 10-5 4V3l5 4L7 17") }
    val Bug: ImageVector by lazy { icon("Bug", "M12 7h0a4 4 0 0 1 4 4v4a4 4 0 0 1 -4 4h-0a4 4 0 0 1 -4 -4v-4a4 4 0 0 1 4 -4z", "M12 7V4M9 4l1.5 2M15 4l-1.5 2M4 11h4M16 11h4M4 17h4M16 17h4") }
    val Bulb: ImageVector by lazy { icon("Bulb", "M9 18h6M10 21h4M8 14a6 6 0 1 1 8 0c-.7.7-1 1.3-1 2H9c0-.7-.3-1.3-1-2z") }
    val Button: ImageVector by lazy { icon("Button", "M4 12a8 8 0 1 0 16 0a8 8 0 1 0 -16 0z", "M8 12a4 4 0 1 0 8 0a4 4 0 1 0 -8 0z") }
    val Camera: ImageVector by lazy { icon("Camera", "M4 8h3l2-3h6l2 3h3v11H4z", "M8.5 13a3.5 3.5 0 1 0 7 0a3.5 3.5 0 1 0 -7 0z") }
    val Ccw: ImageVector by lazy { icon("Ccw", "M4 12a8 8 0 1 0 2.3-5.6", "M4 4v4h4") }
    val Chat: ImageVector by lazy { icon("Chat", "M4 5h16v11H9l-5 4z") }
    val Check: ImageVector by lazy { icon("Check", "M5 12.5l4.5 4.5L19 7.5") }
    val Checkc: ImageVector by lazy { icon("Checkc", "M4 12a8 8 0 1 0 16 0a8 8 0 1 0 -16 0z", "M8.5 12.5l2.5 2.5 4.5-5") }
    val Close: ImageVector by lazy { icon("Close", "M6 6l12 12M18 6L6 18") }
    val Code: ImageVector by lazy { icon("Code", "M8 7l-5 5 5 5M16 7l5 5-5 5") }
    val Collection: ImageVector by lazy { icon("Collection", "M12 3l9 5-9 5-9-5z", "M3 13l9 5 9-5") }
    val Cw: ImageVector by lazy { icon("Cw", "M20 12a8 8 0 1 1-2.3-5.6", "M20 4v4h-4") }
    val Diff: ImageVector by lazy { icon("Diff", "M8 12a4 4 0 1 0 8 0a4 4 0 1 0 -8 0z", "M2 12h6M16 12h6M12 2v6M12 16v6", "M3.5 12a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0 -17 0z") }
    val Dnr: ImageVector by lazy { icon("Dnr", "M6 5v14M12 5v14M18 5v7M6 12h12") }
    val Doc: ImageVector by lazy { icon("Doc", "M6 3h8l4 4v14H6z", "M14 3v4h4M9 12h6M9 16h6") }
    val Dots: ImageVector by lazy { icon("Dots", "M5 6a1 1 0 1 0 2 0a1 1 0 1 0 -2 0z", "M11 6a1 1 0 1 0 2 0a1 1 0 1 0 -2 0z", "M17 6a1 1 0 1 0 2 0a1 1 0 1 0 -2 0z", "M5 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0z", "M11 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0z", "M17 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0z", "M5 18a1 1 0 1 0 2 0a1 1 0 1 0 -2 0z", "M11 18a1 1 0 1 0 2 0a1 1 0 1 0 -2 0z", "M17 18a1 1 0 1 0 2 0a1 1 0 1 0 -2 0z") }
    val Down: ImageVector by lazy { icon("Down", "M6 9l6 6 6-6") }
    val Dual: ImageVector by lazy { icon("Dual", "M5 8h4a2 2 0 0 1 2 2v4a2 2 0 0 1 -2 2h-4a2 2 0 0 1 -2 -2v-4a2 2 0 0 1 2 -2z", "M15 8h4a2 2 0 0 1 2 2v4a2 2 0 0 1 -2 2h-4a2 2 0 0 1 -2 -2v-4a2 2 0 0 1 2 -2z") }
    val Editor: ImageVector by lazy { icon("Editor", "M5 3h4a2 2 0 0 1 2 2v4a2 2 0 0 1 -2 2h-4a2 2 0 0 1 -2 -2v-4a2 2 0 0 1 2 -2z", "M15 3h4a2 2 0 0 1 2 2v4a2 2 0 0 1 -2 2h-4a2 2 0 0 1 -2 -2v-4a2 2 0 0 1 2 -2z", "M5 13h4a2 2 0 0 1 2 2v4a2 2 0 0 1 -2 2h-4a2 2 0 0 1 -2 -2v-4a2 2 0 0 1 2 -2z", "M17 13v8M13 17h8") }
    val Ext: ImageVector by lazy { icon("Ext", "M14 5h5v5M19 5l-8 8M11 7H6a1 1 0 0 0-1 1v10a1 1 0 0 0 1 1h10a1 1 0 0 0 1-1v-5") }
    val File: ImageVector by lazy { icon("File", "M6 3h8l4 4v14H6z", "M14 3v4h4") }

    val Vibrate: ImageVector by lazy { icon("Vibrate", "M10 4h4a2 2 0 0 1 2 2v12a2 2 0 0 1 -2 2h-4a2 2 0 0 1 -2 -2v-12a2 2 0 0 1 2 -2z", "M4.500 9l-1.500 1.500 1.500 1.500-1.500 1.500 1.500 1.500M19.500 9l1.500 1.500-1.500 1.500 1.500 1.500-1.500 1.500") }
    val WJoystick: ImageVector by lazy { icon("WJoystick", "M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0z", "M8.5 12a3.5 3.5 0 1 0 7.0 0a3.5 3.5 0 1 0 -7.0 0z") }
    val WToggle: ImageVector by lazy { icon("WToggle", "M8 7h8a5 5 0 0 1 0 10h-8a5 5 0 0 1 0 -10z", "M13 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0z") }
    val WSlider: ImageVector by lazy { icon("WSlider", "M12 3v18", "M9.5 10h5a1.5 1.5 0 0 1 1.5 1.5v2a1.5 1.5 0 0 1 -1.5 1.5h-5a1.5 1.5 0 0 1 -1.5 -1.5v-2a1.5 1.5 0 0 1 1.5 -1.5z") }
    val WWheel: ImageVector by lazy { icon("WWheel", "M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0z", "M9.5 12a2.5 2.5 0 1 0 5.0 0a2.5 2.5 0 1 0 -5.0 0z", "M3.5 10.5h6M14.5 10.5h6M12 14.5V21") }
    val WPedals: ImageVector by lazy { icon("WPedals", "M6 9h3a2 2 0 0 1 2 2v7a2 2 0 0 1 -2 2h-3a2 2 0 0 1 -2 -2v-7a2 2 0 0 1 2 -2z", "M16 4h2a2 2 0 0 1 2 2v12a2 2 0 0 1 -2 2h-2a2 2 0 0 1 -2 -2v-12a2 2 0 0 1 2 -2z") }
    val WSpeedo: ImageVector by lazy { icon("WSpeedo", "M4 17a8 8 0 1 1 16 0", "M12 17l4-5") }
    val WTilt: ImageVector by lazy { icon("WTilt", "M3 17h18M5 13l14-5", "M11 17a1 1 0 1 0 2 0a1 1 0 1 0 -2 0z") }
    val WStepper: ImageVector by lazy { icon("WStepper", "M5 9l7-5 7 5M5 15l7 5 7-5") }

    val Download: ImageVector by lazy { icon("Download", "M12 4v11", "M7 10l5 5 5-5", "M5 20h14") }

    val Pneumatic: ImageVector by lazy { icon("Pneumatic", "M2 9h13v6H2z", "M15 12h7", "M19 9v6", "M6 9V6h4") }
    val Tire: ImageVector by lazy { icon("Tire", "M12 2a10 10 0 1 0 0 20a10 10 0 1 0 0-20z", "M12 6.5a5.5 5.5 0 1 0 0 11a5.5 5.5 0 1 0 0-11z", "M12 10.5a1.5 1.5 0 1 0 0 3a1.5 1.5 0 1 0 0-3z", "M12 2v4.5", "M12 17.5V22", "M2 12h4.5", "M17.5 12H22", "M4.9 4.9l3.2 3.2", "M15.9 15.9l3.2 3.2", "M4.9 19.1l3.2-3.2", "M15.9 8.1l3.2-3.2") }
    val Gear: ImageVector by lazy { icon("Gear", "M9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0z", "M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 0 1 0 2.83 2 2 0 0 1-2.83 0l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 0 1-2 2 2 2 0 0 1-2-2v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 0 1-2.83 0 2 2 0 0 1 0-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 0 1-2-2 2 2 0 0 1 2-2h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 0 1 0-2.83 2 2 0 0 1 2.83 0l.06.06a1.65 1.65 0 0 0 1.82.33H9a1.65 1.65 0 0 0 1-1.51V3a2 2 0 0 1 2-2 2 2 0 0 1 2 2v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 0 1 2.83 0 2 2 0 0 1 0 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82V9a1.65 1.65 0 0 0 1.51 1H21a2 2 0 0 1 2 2 2 2 0 0 1-2 2h-.09a1.65 1.65 0 0 0-1.51 1z") }
    val Gears: ImageVector by lazy { icon("Gears", "M6 9a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z", "M8 3.5v2M8 12.5v2M2.5 9h2M11.5 9h2M4.1 5.1l1.4 1.4M10.5 11.5l1.4 1.4M11.9 5.1l-1.4 1.4M5.5 11.5l-1.4 1.4", "M15.4 17a1.6 1.6 0 1 0 3.2 0a1.6 1.6 0 1 0 -3.2 0z", "M17 12.8v1.6M17 19.6v1.6M12.8 17h1.6M19.6 17h1.6M14 14l1.1 1.1M18.9 18.9L20 20M20 14l-1.1 1.1M15.1 18.9L14 20") }
    val Globe: ImageVector by lazy { icon("Globe", "M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0z", "M3 12h18M12 3c3 3.2 3 14.8 0 18M12 3c-3 3.2-3 14.8 0 18") }
    val Heart: ImageVector by lazy { icon("Heart", "M12 20s-7-4.5-7-10a4 4 0 0 1 7-2.6A4 4 0 0 1 19 10c0 5.5-7 10-7 10z") }
    val Home: ImageVector by lazy { icon("Home", "M4 11l8-7 8 7v8a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1z", "M10 20v-5h4v5") }
    val Hub: ImageVector by lazy { icon("Hub", "M6 7h12a3 3 0 0 1 3 3v6a3 3 0 0 1 -3 3h-12a3 3 0 0 1 -3 -3v-6a3 3 0 0 1 3 -3z", "M3 11h18M10 7V5h4v2") }
    val Image: ImageVector by lazy { icon("Image", "M5 4h14a2 2 0 0 1 2 2v12a2 2 0 0 1 -2 2h-14a2 2 0 0 1 -2 -2v-12a2 2 0 0 1 2 -2z", "M7 10a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z", "M21 16l-5-5-9 9") }
    val Info: ImageVector by lazy { icon("Info", "M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0z", "M12 11v5M12 8h.01") }
    val Input: ImageVector by lazy { icon("Input", "M4 8h9M17 8h3M4 16h3M11 16h9", "M13 8a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z", "M7 16a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z") }
    val Layers: ImageVector by lazy { icon("Layers", "M12 3l9 5-9 5-9-5z", "M3 13l9 5 9-5") }
    val Left: ImageVector by lazy { icon("Left", "M15 5l-7 7 7 7") }
    val Link: ImageVector by lazy { icon("Link", "M10 14a4 4 0 0 1 0-5.66l3-3a4 4 0 0 1 5.66 5.66l-1.5 1.5", "M14 10a4 4 0 0 1 0 5.66l-3 3a4 4 0 0 1-5.66-5.66l1.5-1.5") }
    val Logic: ImageVector by lazy { icon("Logic", "M3 6a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z", "M3 18a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z", "M17 12a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z", "M7 6h4a4 4 0 0 1 4 4a2 2 0 0 0 2 2M7 18h4a4 4 0 0 0 4-4") }
    val Mail: ImageVector by lazy { icon("Mail", "M5 5h14a2 2 0 0 1 2 2v10a2 2 0 0 1 -2 2h-14a2 2 0 0 1 -2 -2v-10a2 2 0 0 1 2 -2z", "M3 7l9 6 9-6") }
    val Mech: ImageVector by lazy { icon("Mech", "M9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0z", "M12 2v4M12 18v4M2 12h4M18 12h4M5 5l2.800 2.800M16.200 16.200L19 19M19 5l-2.800 2.800M7.800 16.200L5 19") }
    val Minus: ImageVector by lazy { icon("Minus", "M5 12h14") }
    val Moon: ImageVector by lazy { icon("Moon", "M20 14.5A8 8 0 1 1 9.5 4a6.5 6.5 0 0 0 10.5 10.5z") }
    val More: ImageVector by lazy { icon("More", "M10.6 5a1.4 1.4 0 1 0 2.8 0a1.4 1.4 0 1 0 -2.8 0z", "M10.6 12a1.4 1.4 0 1 0 2.8 0a1.4 1.4 0 1 0 -2.8 0z", "M10.6 19a1.4 1.4 0 1 0 2.8 0a1.4 1.4 0 1 0 -2.8 0z") }
    val Motor: ImageVector by lazy { icon("Motor", "M5 8h9a2 2 0 0 1 2 2v4a2 2 0 0 1 -2 2h-9a2 2 0 0 1 -2 -2v-4a2 2 0 0 1 2 -2z", "M16 12h5") }
    val Pad: ImageVector by lazy { icon("Pad", "M7 7h10a4 4 0 0 1 4 4v3.5a2.5 2.5 0 0 1-4.5 1.5L15 14H9l-1.5 2A2.5 2.5 0 0 1 3 14.5V11a4 4 0 0 1 4-4z", "M7.5 10v3M6 11.5h3", "M14.7 10.5a0.8 0.8 0 1 0 1.6 0a0.8 0.8 0 1 0 -1.6 0z", "M16.7 12.5a0.8 0.8 0 1 0 1.6 0a0.8 0.8 0 1 0 -1.6 0z") }
    val Palette: ImageVector by lazy { icon("Palette", "M12 3a9 9 0 1 0 0 18c1.5 0 2-1 2-2 0-1.5-1-1.5-1-3s1-2 2.500-2H18a3 3 0 0 0 3-3c0-4.500-4-8-9-8z", "M6.5 11a1 1 0 1 0 2 0a1 1 0 1 0 -2 0z", "M9 7.5a1 1 0 1 0 2 0a1 1 0 1 0 -2 0z", "M14 7.5a1 1 0 1 0 2 0a1 1 0 1 0 -2 0z") }
    val Pencil: ImageVector by lazy { icon("Pencil", "M4 20l1-4L16 5l3 3L8 19z") }
    val Pin: ImageVector by lazy { icon("Pin", "M9 3h6l-1 6 4 3v2H6v-2l4-3zM12 14v7") }
    val Play: ImageVector by lazy { icon("Play", "M7 5l12 7-12 7z") }
    val Plug: ImageVector by lazy { icon("Plug", "M9 3v5M15 3v5M6 8h12v3a6 6 0 0 1-12 0zM12 17v4") }
    val Plus: ImageVector by lazy { icon("Plus", "M12 5v14M5 12h14") }
    val Projects: ImageVector by lazy { icon("Projects", "M3 7a1 1 0 0 1 1-1h5l2 2h9a1 1 0 0 1 1 1v9a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1z") }
    val Radar: ImageVector by lazy { icon("Radar", "M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0z", "M7 12a5 5 0 1 0 10 0a5 5 0 1 0 -10 0z", "M12 12l6-6") }
    val Rc: ImageVector by lazy { icon("Rc", "M7.5 7h9a5 5 0 0 1 5 5v0a5 5 0 0 1 -5 5h-9a5 5 0 0 1 -5 -5v-0a5 5 0 0 1 5 -5z", "M7 10.5v3M5.5 12h3", "M15.5 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0z") }
    val Refresh: ImageVector by lazy { icon("Refresh", "M20 11a8 8 0 1 0-2.300 5.700M20 4v7h-7") }
    val Right: ImageVector by lazy { icon("Right", "M9 5l7 7-7 7") }
    val Rocket: ImageVector by lazy { icon("Rocket", "M5 15c-1 1-1.5 4-1.5 4s3-.5 4-1.5M9 15l-2-2c1-4 4.5-9 11-9.5-.5 6.5-5.5 10-9.5 11z", "M13 9.5a1.5 1.5 0 1 0 3 0a1.5 1.5 0 1 0 -3 0z") }
    val Rotate: ImageVector by lazy { icon("Rotate", "M20 12a8 8 0 1 1-2.3-5.6", "M20 4v4h-4") }
    val Search: ImageVector by lazy { icon("Search", "M4.5 11a6.5 6.5 0 1 0 13 0a6.5 6.5 0 1 0 -13 0z", "M16 16l4.5 4.5") }
    val Send: ImageVector by lazy { icon("Send", "M4 12l16-8-6 16-3-7z") }
    val Servo: ImageVector by lazy { icon("Servo", "M20 12a8 8 0 1 1-8-8", "M16 4h4v4", "M10 12a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z") }
    val Share: ImageVector by lazy { icon("Share", "M15.5 5a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0 -5 0z", "M3.5 12a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0 -5 0z", "M15.5 19a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0 -5 0z", "M8.2 10.8l7.6-4.4M8.2 13.2l7.6 4.4") }
    val Shield: ImageVector by lazy { icon("Shield", "M12 3l8 3v6c0 4.5-3.5 8-8 9-4.5-1-8-4.5-8-9V6z", "M9 12l2 2 4-4") }
    val Shift: ImageVector by lazy { icon("Shift", "M3.4 5a1.6 1.6 0 1 0 3.2 0a1.6 1.6 0 1 0 -3.2 0z", "M10.4 5a1.6 1.6 0 1 0 3.2 0a1.6 1.6 0 1 0 -3.2 0z", "M17.4 5a1.6 1.6 0 1 0 3.2 0a1.6 1.6 0 1 0 -3.2 0z", "M3.4 19a1.6 1.6 0 1 0 3.2 0a1.6 1.6 0 1 0 -3.2 0z", "M10.4 19a1.6 1.6 0 1 0 3.2 0a1.6 1.6 0 1 0 -3.2 0z", "M5 6.6v10.8M12 6.6v10.8M19 6.6V12H5") }
    val Sliders: ImageVector by lazy { icon("Sliders", "M4 8h9M17 8h3M4 16h3M11 16h9", "M13 8a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z", "M7 16a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z") }
    val Sort: ImageVector by lazy { icon("Sort", "M7 5v14M4 16l3 3 3-3M17 19V5M14 8l3-3 3 3") }
    val Spark: ImageVector by lazy { icon("Spark", "M10 3l1.800 5.200L17 10l-5.200 1.800L10 17l-1.800-5.200L3 10l5.200-1.800zM18 15l.900 2.100L21 18l-2.100.900L18 21l-.900-2.100L15 18l2.100-.900z") }
    val Speedo: ImageVector by lazy { icon("Speedo", "M4 17a8 8 0 1 1 16 0", "M12 17l4-5") }
    val Spring: ImageVector by lazy { icon("Spring", "M12 2v3M12 19v3M7 5h10M7 19h10M8 7.5l8 2-8 2 8 2-8 2 8 1.5") }
    val Star: ImageVector by lazy { icon("Star", "M12 3l2.8 5.8 6.2.9-4.5 4.4 1 6.2L12 17.4l-5.5 2.9 1-6.2L3 9.7l6.2-.9z") }
    val Steer: ImageVector by lazy { icon("Steer", "M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0z", "M9.5 12a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0 -5 0z", "M3.5 10.5h6M14.5 10.5h6M12 14.5V21") }
    val Stepper: ImageVector by lazy { icon("Stepper", "M5 9l7-5 7 5M5 15l7 5 7-5") }
    val Sun: ImageVector by lazy { icon("Sun", "M8 12a4 4 0 1 0 8 0a4 4 0 1 0 -8 0z", "M12 2v2M12 20v2M2 12h2M20 12h2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M19.1 4.9l-1.4 1.4M6.3 17.7l-1.4 1.4") }
    val Tg: ImageVector by lazy { icon("Tg", "M21 4L3 11l6 2 2 6 3-4 5 4z", "M9 13l9-7") }
    val Tilt: ImageVector by lazy { icon("Tilt", "M3 17h18M5 13l14-5", "M11 17a1 1 0 1 0 2 0a1 1 0 1 0 -2 0z") }
    val Timer: ImageVector by lazy { icon("Timer", "M4.5 13a7.5 7.5 0 1 0 15 0a7.5 7.5 0 1 0 -15 0z", "M12 9.5V13l2.5 2M10 2.5h4") }
    val Tools: ImageVector by lazy { icon("Tools", "M14.5 6.5a4 4 0 0 0-5.3 5.3L3.5 17.5l3 3 5.7-5.7a4 4 0 0 0 5.3-5.3l-2.6 2.6-2.4-.6-.6-2.4z") }
    val Trash: ImageVector by lazy { icon("Trash", "M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13M10 11v6M14 11v6") }
    val Up: ImageVector by lazy { icon("Up", "M6 15l6-6 6 6") }
    val Upload: ImageVector by lazy { icon("Upload", "M12 16V4M7 9l5-5 5 5M5 20h14") }
    val Video: ImageVector by lazy { icon("Video", "M5 6h9a2 2 0 0 1 2 2v8a2 2 0 0 1 -2 2h-9a2 2 0 0 1 -2 -2v-8a2 2 0 0 1 2 -2z", "M16 10l5-3v10l-5-3") }
    val Warn: ImageVector by lazy { icon("Warn", "M12 3l9.5 17h-19z", "M12 10v4M12 17.5v.5") }
    val Wifi: ImageVector by lazy { icon("Wifi", "M2 3l20 18M8.5 16.5a5 5 0 0 1 7 0M5 13a10 10 0 0 1 5-2.7M19 13a10 10 0 0 0-2.5-1.8M12 20h.01") }
    val X: ImageVector by lazy { icon("X", "M6 6l12 12M18 6L6 18") }
    val Zip: ImageVector by lazy { icon("Zip", "M6 3h8l4 4v14H6z", "M14 3v4h4M10 7h1M10 10h1M10 13h1M10 16h2v2h-2z") }
}
