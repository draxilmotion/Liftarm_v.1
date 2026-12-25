package com.draxilmotion.liftarm.ui

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.draxilmotion.liftarm.R
import com.draxilmotion.liftarm.ui.design.LiftIcons
import com.draxilmotion.liftarm.ui.design.LiftSwitch
import com.draxilmotion.liftarm.ui.theme.LiftTheme
import com.draxilmotion.liftarm.util.StorageUtils
import java.io.File
import kotlin.math.roundToInt

data class RcPanelLook(
    val theme: String = "standard",
    val photoPath: String? = null,
    val dots: Boolean = true
)

object RcPanelLookStore {
    private fun prefs(context: Context) = context.getSharedPreferences("rc_panel_look", Context.MODE_PRIVATE)

    fun load(context: Context, profileId: String): RcPanelLook {
        val p = prefs(context)
        return RcPanelLook(
            theme = p.getString("${profileId}_theme", "standard") ?: "standard",
            photoPath = p.getString("${profileId}_photo", null)?.takeIf { File(it).exists() },
            dots = p.getBoolean("${profileId}_dots", true)
        )
    }

    fun clear(context: Context, profileId: String) {
        prefs(context).edit()
            .remove("${profileId}_theme")
            .remove("${profileId}_photo")
            .remove("${profileId}_dots")
            .apply()
    }

    fun save(context: Context, profileId: String, look: RcPanelLook) {
        prefs(context).edit()
            .putString("${profileId}_theme", look.theme)
            .putString("${profileId}_photo", look.photoPath)
            .putBoolean("${profileId}_dots", look.dots)
            .apply()
    }
}

@Composable
fun RcCanvasBackground(look: RcPanelLook, modifier: Modifier = Modifier) {
    val c = LiftTheme.colors
    Box(modifier.fillMaxSize().background(c.bg)) {
        RcThemeBackground(look.theme)
        val bitmap = remember(look.photoPath) {
            look.photoPath?.let { path -> StorageUtils.decodeSampled(path) }
        }
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        if (look.dots) {
            val dot = if (c.isDark) Color.White.copy(alpha = 0.07f) else Color.Black.copy(alpha = 0.07f)
            Canvas(Modifier.fillMaxSize()) {
                val step = 24.dp.toPx()
                val r = 1.dp.toPx()
                var y = step / 2
                while (y < size.height) {
                    var x = step / 2
                    while (x < size.width) {
                        drawCircle(dot, r, Offset(x, y))
                        x += step
                    }
                    y += step
                }
            }
        }
    }
}

@Composable
fun RcGlassRoundButton(icon: ImageVector, description: String, onClick: () -> Unit, modifier: Modifier = Modifier, size: Dp = 44.dp) {
    val c = LiftTheme.colors
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(c.glass)
            .border(1.dp, c.glassRim, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = c.text, modifier = Modifier.size(20.dp))
    }
}

@Composable
fun RcSectionLabel(text: String) {
    Text(
        text.uppercase(),
        style = LiftTheme.type.label.copy(fontSize = 11.sp, letterSpacing = 1.sp),
        color = LiftTheme.colors.muted
    )
}

@Composable
fun RcChip(text: String, selected: Boolean, onClick: () -> Unit, height: Dp = 30.dp, enabled: Boolean = true) {
    val c = LiftTheme.colors
    val shape = RoundedCornerShape(height / 2)
    Box(
        Modifier
            .height(height)
            .clip(shape)
            .background(if (selected) LiftTheme.accent.copy(alpha = 0.18f) else c.card2)
            .border(1.dp, if (selected) LiftTheme.accent.copy(alpha = 0.6f) else Color.Transparent, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            style = LiftTheme.type.bodySmall.copy(fontSize = 13.sp),
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) LiftTheme.accent else c.text,
            maxLines = 1
        )
    }
}

@Composable
fun RcLabeledToggle(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        LiftSwitch(checked = checked, onCheckedChange = onCheckedChange)
        Text(label, style = LiftTheme.type.caption.copy(fontSize = 11.sp), color = LiftTheme.colors.muted, maxLines = 1)
    }
}

@Composable
fun RcSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    steps: Int = 0,
    onValueChangeFinished: () -> Unit = {},
    dialog: Boolean = false
) {
    val c = LiftTheme.colors
    val currentChange by rememberUpdatedState(onValueChange)
    val currentFinish by rememberUpdatedState(onValueChangeFinished)
    var widthPx by remember { mutableIntStateOf(1) }
    val density = LocalDensity.current
    val thumbPx = with(density) { 18.dp.toPx() }
    val trackPx = (widthPx - thumbPx).coerceAtLeast(1f)
    val fraction = ((value - range.start) / (range.endInclusive - range.start)).coerceIn(0f, 1f)
    fun valueAt(x: Float): Float {
        var f = ((x - thumbPx / 2f) / trackPx).coerceIn(0f, 1f)
        if (steps > 0) {
            val n = steps + 1
            f = (f * n).roundToInt() / n.toFloat()
        }
        return range.start + f * (range.endInclusive - range.start)
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth()) {
            Text(
                label,
                style = LiftTheme.type.caption.copy(fontSize = if (dialog) 13.sp else 12.sp),
                color = if (dialog) c.text else c.muted,
                modifier = Modifier.weight(1f),
                maxLines = 1
            )
            Text(valueText, style = LiftTheme.type.number.copy(fontSize = if (dialog) 13.sp else 12.sp), color = c.text)
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(18.dp)
                .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
                .pointerInput(range, steps) {
                    detectTapGestures { currentChange(valueAt(it.x)); currentFinish() }
                }
                .pointerInput(range, steps) {
                    detectHorizontalDragGestures(
                        onDragEnd = { currentFinish() },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            currentChange(valueAt(change.position.x))
                        }
                    )
                },
            contentAlignment = Alignment.CenterStart
        ) {
            Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(c.card2))
            Box(Modifier.width(with(density) { (thumbPx / 2f + fraction * trackPx).toDp() }).height(6.dp).clip(RoundedCornerShape(3.dp)).background(LiftTheme.accent))
            if (steps in 1..20) {
                val n = steps + 1
                for (i in 0..n) {
                    val f = i / n.toFloat()
                    val x = with(density) { (thumbPx / 2f + f * trackPx).toDp() } - 3.dp
                    Box(Modifier.offset(x = x).size(6.dp).clip(CircleShape).background(if (f <= fraction) c.bg else c.muted))
                }
            }
            val thumbX = with(density) { (fraction * trackPx).toDp() }
            Box(Modifier.offset(x = thumbX).size(18.dp).clip(CircleShape).background(LiftTheme.accent))
        }
    }
}

fun rcWidgetIcon(type: RcWidgetType): ImageVector = when (type) {
    RcWidgetType.JOYSTICK -> LiftIcons.WJoystick
    RcWidgetType.BUTTON -> LiftIcons.Button
    RcWidgetType.DUAL_BUTTON -> LiftIcons.Dual
    RcWidgetType.TOGGLE -> LiftIcons.WToggle
    RcWidgetType.SLIDER -> LiftIcons.WSlider
    RcWidgetType.STEERING_WHEEL -> LiftIcons.WWheel
    RcWidgetType.PEDALS -> LiftIcons.WPedals
    RcWidgetType.GEARBOX -> LiftIcons.Dnr
    RcWidgetType.SPEEDOMETER -> LiftIcons.WSpeedo
    RcWidgetType.BATTERY -> LiftIcons.Battery
    RcWidgetType.TILT_MONITOR -> LiftIcons.WTilt
    RcWidgetType.STEPPER -> LiftIcons.WStepper
    RcWidgetType.BUWIZZ_POWER -> LiftIcons.Bolt
}

@Composable
fun RcPaletteTile(label: String, type: RcWidgetType, modifier: Modifier = Modifier) {
    val c = LiftTheme.colors
    val widgetYellow = Color(0xFFF5C400)
    Column(
        modifier
            .size(width = 76.dp, height = 78.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(c.card2)
            .border(1.dp, c.rim, RoundedCornerShape(18.dp)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier.size(36.dp).clip(CircleShape).background(widgetYellow.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(rcWidgetIcon(type), contentDescription = null, tint = widgetYellow, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(
            label,
            style = LiftTheme.type.caption.copy(fontSize = 11.sp),
            fontWeight = FontWeight.Medium,
            color = c.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}

@Composable
fun RcFloatingCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val c = LiftTheme.colors
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier
            .shadow(16.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(shape)
            .background(c.card)
            .border(1.dp, c.rim, shape)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
    ) { content() }
}

@Composable
fun RcNoDeviceCard(
    title: String,
    subtitle: String,
    buttonText: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LiftTheme.colors
    RcFloatingCard(modifier.widthIn(max = 470.dp).fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                Modifier.size(56.dp).clip(CircleShape).background(LiftTheme.accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = LiftTheme.accent, modifier = Modifier.size(28.dp))
            }
            Text(title, style = LiftTheme.type.heading, color = c.text, textAlign = TextAlign.Center)
            Text(subtitle, style = LiftTheme.type.bodySmall, color = c.muted, textAlign = TextAlign.Center)
            Row(
                Modifier
                    .height(44.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(LiftTheme.accent)
                    .clickable(onClick = onClick)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(icon, contentDescription = null, tint = c.onAccent, modifier = Modifier.size(18.dp))
                Text(buttonText, style = LiftTheme.type.bodySmall, fontWeight = FontWeight.SemiBold, color = c.onAccent)
            }
        }
    }
}

@Composable
fun BoxScope.PanelLookSheet(
    look: RcPanelLook,
    onChange: (RcPanelLook) -> Unit,
    onDismiss: () -> Unit
) {
    val c = LiftTheme.colors
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            val path = StorageUtils.copyUriToInternalStorage(context, uri, "rc_backgrounds")
            if (path != null) {
                StorageUtils.deleteIfInternal(context, look.photoPath)
                onChange(look.copy(photoPath = path))
            }
        }
    }
    Box(
        Modifier
            .matchParentSize()
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onDismiss() }
    )
    RcFloatingCard(
        Modifier
            .align(Alignment.TopEnd)
            .padding(end = 72.dp, top = 12.dp, bottom = 12.dp)
            .width(330.dp)
    ) {
        Column(
            Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.rc_look_title), style = LiftTheme.type.heading.copy(fontSize = 18.sp), color = c.text, modifier = Modifier.weight(1f))
                Box(
                    Modifier.size(36.dp).clip(CircleShape).background(c.card2).border(1.dp, c.glassRim, CircleShape).clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(LiftIcons.Close, contentDescription = stringResource(R.string.rc_close), tint = c.text, modifier = Modifier.size(18.dp))
                }
            }
            RcSectionLabel(stringResource(R.string.rc_look_theme))
            val themes = listOf(
                RcThemeIds.STANDARD to stringResource(R.string.rc_theme_standard),
                RcThemeIds.SPORT to stringResource(R.string.rc_theme_sport),
                RcThemeIds.CAR to stringResource(R.string.rc_theme_car),
                RcThemeIds.CONSTRUCTION to stringResource(R.string.rc_theme_construction),
                RcThemeIds.TECHNIC to stringResource(R.string.rc_theme_technic),
                RcThemeIds.COCKPIT to stringResource(R.string.rc_theme_cockpit),
                RcThemeIds.TRAIN to stringResource(R.string.rc_theme_train),
                RcThemeIds.OFFROAD to stringResource(R.string.rc_theme_offroad)
            )
            themes.chunked(4).forEach { rowThemes ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowThemes.forEach { (id, name) ->
                    val selected = look.theme == id
                    Column(
                        Modifier
                            .weight(1f)
                            .clickable { onChange(look.copy(theme = id)) },
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(40.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(if (selected) 2.dp else 1.dp, if (selected) LiftTheme.accent else c.rim, RoundedCornerShape(14.dp))
                        ) {
                            RcThemeSwatch(id, Modifier.matchParentSize())
                        }
                        var nameSize by remember(name) { mutableStateOf(12f) }
                        Text(
                            name,
                            style = LiftTheme.type.caption.copy(fontSize = nameSize.sp),
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) LiftTheme.accent else c.text,
                            maxLines = 1,
                            softWrap = false,
                            onTextLayout = { if (it.hasVisualOverflow && nameSize > 8f) nameSize -= 0.5f }
                        )
                    }
                }
            }
            }
            RcSectionLabel(stringResource(R.string.rc_look_background))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                RcChip(stringResource(R.string.rc_look_plain), selected = look.photoPath == null, onClick = {
                    StorageUtils.deleteIfInternal(context, look.photoPath)
                    onChange(look.copy(photoPath = null))
                }, height = 36.dp)
                RcChip(stringResource(R.string.rc_look_photo), selected = look.photoPath != null, onClick = { picker.launch("image/*") }, height = 36.dp)
            }
            if (look.photoPath != null) {
                val thumb = remember(look.photoPath) {
                    runCatching {
                        val o = android.graphics.BitmapFactory.Options().apply { inSampleSize = 8 }
                        android.graphics.BitmapFactory.decodeFile(look.photoPath, o)
                    }.getOrNull()
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(c.card2)
                        .clickable { picker.launch("image/*") }
                        .padding(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(Modifier.size(width = 44.dp, height = 36.dp).clip(RoundedCornerShape(10.dp)).background(c.picturePlate)) {
                        if (thumb != null) {
                            Image(thumb.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        }
                    }
                    Text(File(look.photoPath).name, style = LiftTheme.type.caption, color = c.text, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(stringResource(R.string.rc_look_change), style = LiftTheme.type.caption, fontWeight = FontWeight.SemiBold, color = LiftTheme.accent, modifier = Modifier.padding(end = 8.dp))
                }
            }
            Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(LiftIcons.Dots, contentDescription = null, tint = c.muted, modifier = Modifier.size(20.dp))
                Text(stringResource(R.string.rc_look_dots), style = LiftTheme.type.bodySmall, fontWeight = FontWeight.SemiBold, color = c.text, modifier = Modifier.weight(1f))
                LiftSwitch(checked = look.dots, onCheckedChange = { onChange(look.copy(dots = it)) })
            }
        }
    }
}

fun Modifier.rcWidgetBadgeOffset(widget: RcWidget, badgeSpacePx: Int): Modifier =
    this.offset { IntOffset(widget.offsetX.roundToInt(), widget.offsetY.roundToInt() - badgeSpacePx) }


val RcDashedStroke = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)

fun rcGlassFade(base: Color): Brush = Brush.horizontalGradient(listOf(base.copy(alpha = 0f), base.copy(alpha = 0.95f)))

@Composable
fun RcDialogShell(title: String, onDismiss: () -> Unit, width: Dp = 640.dp, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    val c = LiftTheme.colors
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onDismiss() },
            contentAlignment = Alignment.Center
        ) {
            val shape = RoundedCornerShape(28.dp)
            Column(
                Modifier
                    .padding(vertical = 14.dp)
                    .width(width)
                    .heightIn(max = 362.dp)
                    .shadow(20.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
                    .clip(shape)
                    .background(c.card)
                    .border(1.dp, c.rim, shape)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(title, style = LiftTheme.type.heading, color = c.text, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Box(
                        Modifier.size(36.dp).clip(CircleShape).background(c.card2).border(1.dp, c.glassRim, CircleShape).clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(LiftIcons.Close, contentDescription = stringResource(R.string.rc_close), tint = c.text, modifier = Modifier.size(18.dp))
                    }
                }
                androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides c.text) {
                    content()
                }
            }
            com.draxilmotion.liftarm.ui.design.LiftNoticeHost()
        }
    }
}

@Composable
fun RcToggleRow(title: String, description: String?, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val c = LiftTheme.colors
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = LiftTheme.type.bodySmall, fontWeight = FontWeight.SemiBold, color = c.text)
            if (description != null) Text(description, style = LiftTheme.type.caption.copy(fontSize = 12.sp, lineHeight = 17.sp), color = c.muted)
        }
        LiftSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun RcOutlineButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier
            .height(40.dp)
            .clip(shape)
            .border(1.5.dp, LiftTheme.accent, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, style = LiftTheme.type.bodySmall, fontWeight = FontWeight.SemiBold, color = LiftTheme.accent, maxLines = 1)
    }
}

@Composable
fun RcFilledButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    val c = LiftTheme.colors
    val shape = RoundedCornerShape(21.dp)
    Row(
        modifier
            .height(42.dp)
            .clip(shape)
            .background(LiftTheme.accent)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = c.onAccent, modifier = Modifier.size(18.dp))
        Text(text, style = LiftTheme.type.bodySmall, fontWeight = FontWeight.SemiBold, color = c.onAccent, maxLines = 1)
    }
}

@Composable
fun RcStickView(x: Float, y: Float, size: Dp, crosshair: Boolean = false) {
    val c = LiftTheme.colors
    val accent = LiftTheme.accent
    Canvas(Modifier.size(size)) {
        val u = this.size.width / 96f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val outer = 44f * u
        val knob = 13f * u
        drawCircle(c.card2, outer, center)
        drawCircle(Color.White.copy(alpha = 0.2f), outer, center, style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
        if (crosshair) {
            val line = Color.White.copy(alpha = 0.08f)
            drawLine(line, Offset(center.x, 8f * u), Offset(center.x, 88f * u), 1.dp.toPx())
            drawLine(line, Offset(8f * u, center.y), Offset(88f * u, center.y), 1.dp.toPx())
        }
        drawCircle(
            Color.White.copy(alpha = 0.18f), 8f * u, center,
            style = androidx.compose.ui.graphics.drawscope.Stroke(
                1.dp.toPx(),
                pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 2.dp.toPx()))
            )
        )
        val travel = outer - knob
        drawCircle(accent, knob, Offset(center.x + x.coerceIn(-1f, 1f) * travel, center.y + y.coerceIn(-1f, 1f) * travel))
    }
}

@Composable
fun RcPressedChip(text: String, height: Dp = 28.dp) {
    Box(
        Modifier
            .height(height)
            .widthIn(min = height)
            .clip(RoundedCornerShape(height / 2))
            .background(LiftTheme.accent.copy(alpha = 0.2f))
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, style = LiftTheme.type.number.copy(fontSize = if (height > 28.dp) 13.sp else 12.sp), color = LiftTheme.accent, maxLines = 1)
    }
}
