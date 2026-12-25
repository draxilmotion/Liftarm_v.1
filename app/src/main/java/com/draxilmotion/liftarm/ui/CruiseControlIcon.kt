package com.draxilmotion.liftarm.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

val CruiseControlIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "CruiseControl",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(2.603f, 17.42f)
            arcTo(10f, 10f, 0f, true, true, 21.397f, 17.42f)
            lineTo(19.518f, 16.736f)
            arcTo(8f, 8f, 0f, true, false, 4.482f, 16.736f)
            close()
        }

        path(fill = SolidColor(Color.Black)) {
            moveTo(16.015f, 8.266f)
            lineTo(12.983f, 14.689f)
            lineTo(11.017f, 13.311f)
            close()
        }

        path(fill = SolidColor(Color.Black)) {
            moveTo(10.4f, 14f)
            arcTo(1.6f, 1.6f, 0f, true, true, 13.6f, 14f)
            arcTo(1.6f, 1.6f, 0f, true, true, 10.4f, 14f)
            close()
        }
    }.build()
}
