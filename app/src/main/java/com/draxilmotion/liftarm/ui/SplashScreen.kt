package com.draxilmotion.liftarm.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.draxilmotion.liftarm.BuildConfig
import com.draxilmotion.liftarm.R
import com.draxilmotion.liftarm.ui.design.LiftarmLogo
import com.draxilmotion.liftarm.ui.theme.LiftTheme
import com.draxilmotion.liftarm.ui.theme.LiftYellow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(onTimeout: () -> Unit) {
    val c = LiftTheme.colors
    val logo = remember { Animatable(0f) }
    val name = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { logo.animateTo(1f, tween(500, easing = FastOutSlowInEasing)) }
        launch { delay(150); name.animateTo(1f, tween(500, easing = FastOutSlowInEasing)) }
        delay(1900)
        onTimeout()
    }
    val holes = rememberInfiniteTransition(label = "holes")
    Box(Modifier.fillMaxSize().background(c.bg)) {
        Column(
            Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            LiftarmLogo(Modifier.scale(0.8f + 0.2f * logo.value).alpha(logo.value), size = 112.dp)
            Column(
                Modifier.scale(0.8f + 0.2f * name.value).alpha(name.value),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Liftarm", style = LiftTheme.type.title.copy(fontSize = 38.sp), color = c.text)
                Text(stringResource(R.string.splash_tagline), style = LiftTheme.type.bodySmall, color = c.muted)
            }
        }
        Row(
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 120.dp)
                .border(1.dp, c.rim, RoundedCornerShape(18.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            repeat(7) { i ->
                val t by holes.animateFloat(
                    initialValue = 0f, targetValue = 0f,
                    animationSpec = infiniteRepeatable(
                        animation = keyframes {
                            durationMillis = 1800
                            0f at 0
                            0f at 270
                            1f at 630
                            1f at 1440
                            0f at 1800
                        },
                        repeatMode = RepeatMode.Restart,
                        initialStartOffset = StartOffset(i * 180)
                    ),
                    label = "hole$i"
                )
                Box(Modifier.size(14.dp).background(lerp(c.card2, LiftYellow, t), CircleShape))
            }
        }
        Text(
            stringResource(R.string.splash_footer, BuildConfig.VERSION_NAME),
            style = LiftTheme.type.caption,
            color = c.muted,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 48.dp)
        )
    }
}
