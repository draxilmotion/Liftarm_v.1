package com.draxilmotion.liftarm.ui.design

import android.os.Handler
import android.os.Looper
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.draxilmotion.liftarm.ui.theme.LiftTheme
import kotlinx.coroutines.delay

object LiftNotice {
    enum class Kind { INFO, SUCCESS, WARNING, ERROR }

    data class Item(val id: Long, val text: String, val kind: Kind, val durationMs: Long)

    val current = mutableStateOf<Item?>(null)
    internal val hosts = mutableStateListOf<Any>()
    private val main = Handler(Looper.getMainLooper())
    private var counter = 0L

    fun show(text: String, kind: Kind = Kind.INFO, long: Boolean = false) {
        val task = Runnable {
            counter++
            val duration = when {
                long || kind == Kind.WARNING || kind == Kind.ERROR -> 4300L
                text.length > 80 -> 3300L
                else -> 2000L
            }
            current.value = Item(counter, text, kind, duration)
        }
        if (Looper.myLooper() == Looper.getMainLooper()) task.run() else main.post(task)
    }

    fun dismiss(id: Long) {
        val task = Runnable { if (current.value?.id == id) current.value = null }
        if (Looper.myLooper() == Looper.getMainLooper()) task.run() else main.post(task)
    }
}

@Composable
fun LiftNoticeHost(modifier: Modifier = Modifier) {
    val token = remember { Any() }
    DisposableEffect(token) {
        LiftNotice.hosts.add(token)
        onDispose { LiftNotice.hosts.remove(token) }
    }
    val isTop = LiftNotice.hosts.lastOrNull() === token
    val item = LiftNotice.current.value
    var shown by remember { mutableStateOf<LiftNotice.Item?>(null) }
    if (item != null) shown = item

    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    LaunchedEffect(item?.id) {
        if (item != null) {
            when (item.kind) {
                LiftNotice.Kind.ERROR, LiftNotice.Kind.WARNING -> haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.Reject)
                LiftNotice.Kind.SUCCESS -> haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.Confirm)
                LiftNotice.Kind.INFO -> {}
            }
            delay(item.durationMs)
            LiftNotice.dismiss(item.id)
        }
    }

    val c = LiftTheme.colors
    Box(modifier.fillMaxSize().safeDrawingPadding().padding(top = 10.dp, start = 16.dp, end = 16.dp), contentAlignment = Alignment.TopCenter) {
        AnimatedVisibility(
            visible = isTop && item != null,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 }
        ) {
            val notice = shown ?: return@AnimatedVisibility
            val tint = when (notice.kind) {
                LiftNotice.Kind.ERROR -> c.error
                LiftNotice.Kind.WARNING -> Color(0xFFFFB020)
                LiftNotice.Kind.SUCCESS -> c.connected
                LiftNotice.Kind.INFO -> LiftTheme.accent
            }
            val shape = RoundedCornerShape(18.dp)
            Row(
                Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .shadow(16.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
                    .clip(shape)
                    .background(c.card)
                    .border(1.dp, tint.copy(alpha = 0.7f), shape)
                    .clickable { LiftNotice.dismiss(notice.id) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    when (notice.kind) {
                        LiftNotice.Kind.SUCCESS -> LiftIcons.Checkc
                        LiftNotice.Kind.INFO -> LiftIcons.Info
                        else -> LiftIcons.Warn
                    },
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(22.dp)
                )
                Text(notice.text, style = LiftTheme.type.body, color = c.text, modifier = Modifier.weight(1f))
            }
        }
    }
}
