package com.draxilmotion.liftarm.ui.design

import androidx.compose.animation.EnterTransition
import androidx.compose.ui.res.stringResource
import com.draxilmotion.liftarm.R
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.draxilmotion.liftarm.ui.theme.LiftSection
import com.draxilmotion.liftarm.ui.theme.LiftShapes
import com.draxilmotion.liftarm.ui.theme.LiftTheme

val LocalBottomBarSpace = androidx.compose.runtime.compositionLocalOf { 0.dp }

object LiftMotion {
    const val FAST = 200
    const val SCREEN = 250
    val easing = FastOutSlowInEasing

    fun deeperEnter(): EnterTransition =
        slideInHorizontally(tween(SCREEN, easing = easing)) { it / 10 } + fadeIn(tween(SCREEN))
    fun deeperExit(): ExitTransition =
        slideOutHorizontally(tween(SCREEN, easing = easing)) { -it / 20 } + fadeOut(tween(FAST))

    fun backEnter(): EnterTransition =
        slideInHorizontally(tween(SCREEN, easing = easing)) { -it / 20 } + fadeIn(tween(SCREEN))
    fun backExit(): ExitTransition =
        slideOutHorizontally(tween(SCREEN, easing = easing)) { it / 10 } + fadeOut(tween(FAST))

    fun tabEnter(): EnterTransition = fadeIn(tween(FAST))
    fun tabExit(): ExitTransition = fadeOut(tween(FAST))
}

@Composable
private fun pressScale(source: MutableInteractionSource): Float {
    val pressed by source.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) 0.96f else 1f, tween(120), label = "press")
    return s
}

@Composable
fun LiftCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    padding: Dp = 16.dp,
    color: Color = LiftTheme.colors.card,
    content: @Composable ColumnScope.() -> Unit
) {
    val src = remember { MutableInteractionSource() }
    val s = if (onClick != null) pressScale(src) else 1f
    Column(
        modifier
            .scale(s)
            .clip(LiftShapes.card)
            .background(color)
            .border(1.dp, LiftTheme.colors.rim, LiftShapes.card)
            .then(if (onClick != null) Modifier.clickable(interactionSource = src, indication = null, onClick = onClick) else Modifier)
            .padding(padding),
        content = content
    )
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(text.uppercase(), modifier = modifier, style = LiftTheme.type.label, color = LiftTheme.colors.muted)
}

@Composable
fun ListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconTint: Color = LiftTheme.accentInk,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val c = LiftTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (icon != null) {
            Box(Modifier.size(36.dp).clip(LiftShapes.small).background(c.card2), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = LiftTheme.type.body, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) Text(subtitle, style = LiftTheme.type.caption, color = c.muted)
        }
        if (trailing != null) trailing()
        else if (onClick != null) Icon(LiftIcons.Right, contentDescription = null, tint = c.muted, modifier = Modifier.size(20.dp))
    }
}

@Composable
fun ListGroup(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    LiftCard(modifier = modifier.fillMaxWidth(), padding = 0.dp, content = content)
}

@Composable
fun ListDivider() {
    Box(Modifier.fillMaxWidth().padding(start = 16.dp).height(1.dp).background(LiftTheme.colors.rim))
}

enum class PillStyle { Primary, Secondary, Danger }

@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    style: PillStyle = PillStyle.Primary,
    enabled: Boolean = true,
    height: Dp = 48.dp
) {
    val c = LiftTheme.colors
    val (bg, fg) = when (style) {
        PillStyle.Primary -> LiftTheme.accent to c.onAccent
        PillStyle.Secondary -> c.card2 to c.text
        PillStyle.Danger -> c.error.copy(alpha = 0.14f) to c.error
    }
    val src = remember { MutableInteractionSource() }
    Row(
        modifier
            .scale(pressScale(src))
            .height(height)
            .clip(LiftShapes.pill)
            .background(if (enabled) bg else c.card2)
            .clickable(enabled = enabled, interactionSource = src, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val color = if (enabled) fg else c.muted
        if (icon != null) Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
        Text(text, style = LiftTheme.type.button, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun RoundIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    filled: Boolean = false,
    tint: Color? = null
) {
    val c = LiftTheme.colors
    val src = remember { MutableInteractionSource() }
    Box(
        modifier
            .scale(pressScale(src))
            .size(size)
            .clip(CircleShape)
            .background(if (filled) LiftTheme.accent else c.card)
            .border(1.dp, if (filled) Color.Transparent else c.rim, CircleShape)
            .clickable(interactionSource = src, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint ?: if (filled) c.onAccent else c.text, modifier = Modifier.size(size * 0.5f))
    }
}

@Composable
fun ScreenHeader(title: String, onBack: () -> Unit, modifier: Modifier = Modifier, actions: @Composable RowScope.() -> Unit = {}) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        RoundIconButton(LiftIcons.Back, contentDescription = stringResource(R.string.action_back), onClick = onBack)
        Text(title, style = LiftTheme.type.screenTitle, color = LiftTheme.colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        actions()
    }
}

@Composable
fun SegmentedTabs(items: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = LiftTheme.colors
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .clip(LiftShapes.card)
            .background(c.card)
            .border(1.dp, c.rim, LiftShapes.card)
            .padding(4.dp)
    ) {
        val itemWidth = maxWidth / items.size
        val x by animateDpAsState(itemWidth * selectedIndex, spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow), label = "tab")
        Box(Modifier.offset(x = x).width(itemWidth).height(40.dp).clip(RoundedCornerShape(20.dp)).background(LiftTheme.accent))
        Row(Modifier.fillMaxWidth()) {
            items.forEachIndexed { i, label ->
                val color by animateColorAsState(if (i == selectedIndex) c.onAccent else c.muted, tween(LiftMotion.FAST), label = "tabText")
                Box(
                    Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(20.dp))
                        .clickable(role = Role.Tab, indication = null, interactionSource = remember { MutableInteractionSource() }) { onSelect(i) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, style = LiftTheme.type.button.copy(fontSize = LiftTheme.type.caption.fontSize), color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
fun LiftChip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = LiftTheme.colors
    val bg by animateColorAsState(if (selected) LiftTheme.accent.copy(alpha = 0.18f) else c.card2, tween(LiftMotion.FAST), label = "chipBg")
    Box(
        modifier
            .height(36.dp)
            .clip(LiftShapes.pill)
            .background(bg)
            .border(1.dp, if (selected) LiftTheme.accent.copy(alpha = 0.6f) else Color.Transparent, LiftShapes.pill)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, style = LiftTheme.type.caption, color = if (selected) LiftTheme.accentInk else c.text, maxLines = 1)
    }
}

@Composable
fun LiftSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = LiftIcons.Search
) {
    val c = LiftTheme.colors
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = LiftTheme.type.body.copy(color = c.text),
        cursorBrush = SolidColor(LiftTheme.accent),
        modifier = modifier.fillMaxWidth(),
        decorationBox = { inner ->
            Row(
                Modifier.height(48.dp).clip(LiftShapes.pill).background(c.card).border(1.dp, c.rim, LiftShapes.pill).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(icon, contentDescription = null, tint = c.muted, modifier = Modifier.size(20.dp))
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) Text(placeholder, style = LiftTheme.type.body, color = c.muted, maxLines = 1)
                    inner()
                }
            }
        }
    )
}

@Composable
fun LiftSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val c = LiftTheme.colors
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val x by animateDpAsState(if (checked) 21.dp else 3.dp, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium), label = "switch")
    val track by animateColorAsState(if (checked) LiftTheme.accent else c.card2, tween(LiftMotion.FAST), label = "track")
    val knob by animateColorAsState(if (checked) c.onAccent else c.muted, tween(LiftMotion.FAST), label = "knob")
    Box(
        modifier
            .size(width = 46.dp, height = 28.dp)
            .clip(LiftShapes.pill)
            .background(track)
            .border(1.dp, if (checked) Color.Transparent else c.muted.copy(alpha = 0.4f), LiftShapes.pill)
            .clickable(role = Role.Switch) {
                haptic.performHapticFeedback(if (checked) androidx.compose.ui.hapticfeedback.HapticFeedbackType.ToggleOff else androidx.compose.ui.hapticfeedback.HapticFeedbackType.ToggleOn)
                onCheckedChange(!checked)
            }
    ) {
        Box(Modifier.offset(x = x, y = 4.dp).size(20.dp).clip(CircleShape).background(knob))
    }
}

@Composable
fun StepperPill(value: Int, onMinus: () -> Unit, onPlus: () -> Unit, modifier: Modifier = Modifier, minusEnabled: Boolean = true) {
    val c = LiftTheme.colors
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    Row(
        modifier.height(40.dp).clip(LiftShapes.pill).background(c.card2),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).clickable(enabled = minusEnabled) {
            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.SegmentTick)
            onMinus()
        }, contentAlignment = Alignment.Center) {
            Icon(LiftIcons.Minus, contentDescription = stringResource(R.string.action_less), tint = if (minusEnabled) c.text else c.muted, modifier = Modifier.size(18.dp))
        }
        Text("$value", style = LiftTheme.type.number.copy(fontSize = LiftTheme.type.body.fontSize), color = c.text, textAlign = TextAlign.Center, modifier = Modifier.widthIn(min = 28.dp))
        Box(Modifier.size(40.dp).clip(CircleShape).clickable {
            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.SegmentTick)
            onPlus()
        }, contentAlignment = Alignment.Center) {
            Icon(LiftIcons.Plus, contentDescription = stringResource(R.string.action_more), tint = c.text, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null
) {
    val c = LiftTheme.colors
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = LiftTheme.type.bodySmall, color = c.text)
            Text(valueText, style = LiftTheme.type.number.copy(fontSize = LiftTheme.type.bodySmall.fontSize), color = c.text)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            onValueChangeFinished = onValueChangeFinished,
            colors = SliderDefaults.colors(
                thumbColor = LiftTheme.accent,
                activeTrackColor = LiftTheme.accent,
                inactiveTrackColor = c.card2,
                activeTickColor = c.onAccent.copy(alpha = 0.5f),
                inactiveTickColor = c.muted
            )
        )
    }
}

@Composable
fun BeamProgress(fraction: Float, modifier: Modifier = Modifier, holes: Int = 11, height: Dp = 26.dp) {
    val c = LiftTheme.colors
    val fill = LiftTheme.accent
    val shown by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(LiftMotion.SCREEN), label = "beam")
    Canvas(modifier.fillMaxWidth().height(height)) {
        val h = size.height
        val r = CornerRadius(h / 2, h / 2)
        drawRoundRect(color = c.card2, cornerRadius = r)
        if (shown > 0f) {
            val w = (size.width * shown).coerceAtLeast(h)
            drawRoundRect(color = fill, size = Size(w, h), cornerRadius = r)
        }
        val step = (size.width - h) / (holes - 1).coerceAtLeast(1)
        for (i in 0 until holes) {
            drawCircle(color = c.card, radius = h * 0.28f, center = Offset(h / 2 + step * i, h / 2))
        }
    }
}

data class NavItem(val label: String, val icon: ImageVector, val section: LiftSection)

@Composable
fun BottomNavPill(items: List<NavItem>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = LiftTheme.colors
    val dark = c.isDark
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(68.dp)
            .clip(LiftShapes.pill)
            .background(c.glass)
            .border(1.dp, c.glassRim, LiftShapes.pill)
            .padding(horizontal = 8.dp, vertical = 8.dp)
    ) {
        val itemWidth = maxWidth / items.size
        val labelStyle = navLabelStyle(items, itemWidth - 8.dp)
        val x by animateDpAsState(itemWidth * selectedIndex, spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow), label = "navX")
        val glow by animateColorAsState(items.getOrNull(selectedIndex)?.section?.fill ?: Color.Transparent, tween(LiftMotion.SCREEN), label = "navGlow")
        Box(
            Modifier.offset(x = x).width(itemWidth).fillMaxHeight().padding(horizontal = 2.dp)
                .shadow(18.dp, LiftShapes.pill, ambientColor = glow, spotColor = glow)
                .clip(LiftShapes.pill)
                .background(glow.copy(alpha = 0.16f))
        )
        Row(Modifier.fillMaxSize()) {
            items.forEachIndexed { i, item ->
                val selected = i == selectedIndex
                val tint by animateColorAsState(if (selected) item.section.ink(dark) else c.muted, tween(LiftMotion.FAST), label = "navTint")
                Column(
                    Modifier.weight(1f).fillMaxHeight().clip(LiftShapes.pill)
                        .clickable(role = Role.Tab, indication = null, interactionSource = remember { MutableInteractionSource() }) { onSelect(i) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(item.icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.height(3.dp))
                    Text(item.label, style = labelStyle, color = tint, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

@Composable
private fun navLabelStyle(items: List<NavItem>, width: Dp): TextStyle {
    val base = LocalTextStyle.current.merge(LiftTheme.type.label.copy(letterSpacing = LiftTheme.type.caption.letterSpacing))
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val labels = items.map { it.label }
    return remember(labels, width, base, density) {
        val available = with(density) { width.toPx() }
        val widest = labels.maxOfOrNull { measurer.measure(it, base, maxLines = 1, softWrap = false).size.width } ?: 0
        if (widest <= available || widest == 0) base
        else base.copy(fontSize = base.fontSize * (available / widest).coerceAtLeast(0.75f))
    }
}

@Composable
fun SideNavPill(
    items: List<NavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    glass: Color = LiftTheme.colors.glass,
    glassRim: Color = LiftTheme.colors.glassRim,
    topButton: (@Composable () -> Unit)? = null
) {
    val c = LiftTheme.colors
    Column(
        modifier
            .width(68.dp)
            .fillMaxHeight()
            .clip(LiftShapes.pill)
            .background(glass)
            .border(1.dp, glassRim, LiftShapes.pill)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (topButton != null) { topButton(); Spacer(Modifier.height(4.dp)) }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val labelStyle = navLabelStyle(items, maxWidth - 8.dp)
            val itemHeight = maxHeight / items.size
            val y by animateDpAsState(itemHeight * selectedIndex, spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow), label = "sideY")
            val glow by animateColorAsState(items.getOrNull(selectedIndex)?.section?.fill ?: Color.Transparent, tween(LiftMotion.SCREEN), label = "sideGlow")
            Box(Modifier.offset(y = y).height(itemHeight).fillMaxWidth(), contentAlignment = Alignment.Center) {
                val pillH = minOf(56.dp, itemHeight - 4.dp)
                Box(
                    Modifier.size(width = 68.dp, height = pillH + 20.dp)
                        .background(androidx.compose.ui.graphics.Brush.radialGradient(listOf(glow.copy(alpha = 0.22f), Color.Transparent)))
                )
                Box(
                    Modifier.size(width = 58.dp, height = pillH)
                        .clip(LiftShapes.pill)
                        .background(glow.copy(alpha = 0.16f))
                )
            }
            Column(Modifier.fillMaxSize()) {
                items.forEachIndexed { i, item ->
                    val selected = i == selectedIndex
                    val tint by animateColorAsState(if (selected) item.section.ink(c.isDark) else c.muted, tween(LiftMotion.FAST), label = "sideTint")
                    Column(
                        Modifier.weight(1f).fillMaxWidth().clickable(role = Role.Tab, indication = null, interactionSource = remember { MutableInteractionSource() }) { onSelect(i) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(item.icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.height(3.dp))
                        Text(item.label, style = labelStyle, color = tint, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}

@Composable
fun LiftDialog(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    dismissible: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(onDismissRequest = onDismiss, properties = androidx.compose.ui.window.DialogProperties(dismissOnBackPress = dismissible, dismissOnClickOutside = dismissible)) {
        var shown by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { shown = true }
        val s by animateFloatAsState(if (shown) 1f else 0.96f, tween(LiftMotion.FAST, easing = LiftMotion.easing), label = "dlgScale")
        val a by animateFloatAsState(if (shown) 1f else 0f, tween(LiftMotion.FAST), label = "dlgAlpha")
        val c = LiftTheme.colors
        Column(
            modifier
                .scale(s)
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(c.card.copy(alpha = a))
                .border(1.dp, c.rim, RoundedCornerShape(28.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = LiftTheme.type.heading, color = c.text, modifier = Modifier.weight(1f))
                if (dismissible) RoundIconButton(LiftIcons.X, contentDescription = stringResource(R.string.action_close), onClick = onDismiss, size = 36.dp)
            }
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides c.text) {
                content()
            }
        }
    }
}
