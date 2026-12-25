package com.draxilmotion.liftarm.ui.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.draxilmotion.liftarm.ui.theme.LiftTheme
import com.draxilmotion.liftarm.ui.theme.LiftYellow

@Composable
fun LiftarmLogo(modifier: Modifier = Modifier, size: Dp = 64.dp) {
    val plate = LiftTheme.colors.card2
    val hole = LiftTheme.colors.bg
    Canvas(modifier.size(size)) {
        val u = this.size.width / 40f
        drawRoundRect(color = plate, cornerRadius = CornerRadius(12 * u, 12 * u))
        rotate(-45f) {
            drawRoundRect(color = LiftYellow, topLeft = Offset(5 * u, 14 * u), size = Size(30 * u, 12 * u), cornerRadius = CornerRadius(6 * u, 6 * u))
            for (x in listOf(11f, 20f, 29f)) drawCircle(color = hole, radius = 3 * u, center = Offset(x * u, 20 * u))
        }
    }
}
