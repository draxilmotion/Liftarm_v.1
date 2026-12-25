package com.draxilmotion.liftarm.ui.tools

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.draxilmotion.liftarm.R
import com.draxilmotion.liftarm.ui.design.LiftCard
import com.draxilmotion.liftarm.ui.design.LiftChip
import com.draxilmotion.liftarm.ui.design.LiftIcons
import com.draxilmotion.liftarm.ui.design.LocalBottomBarSpace
import com.draxilmotion.liftarm.ui.design.SectionLabel
import com.draxilmotion.liftarm.ui.design.SegmentedTabs
import com.draxilmotion.liftarm.ui.theme.LiftShapes
import com.draxilmotion.liftarm.ui.theme.LiftTheme

data class ShockAbsorber(
    val name: String,
    val variant: Int?,
    val blIds: List<String>,
    val length: Double,
    val spring: Int,
    val stiffness: Int,
    val damped: Boolean,
    val maxLoad: Int?,
    val imageRes: Int,
    val colors: List<String>
)

val shockAbsorbers = listOf(
    ShockAbsorber("7157", null, listOf("7157c01", "7157c02"), 6.0, R.string.shock_spring_internal, 0, false, null, R.drawable.render_shock_7157, listOf("A0A5A9", "05131D")),
    ShockAbsorber("731", R.string.shock_variant_old_normal, listOf("731c01", "731c02", "731c05", "731c06"), 6.5, R.string.shock_spring_old_normal, 2, false, 500, R.drawable.render_shock_731on, listOf("C91A09", "9BA19D", "6D6E5C", "0055BF", "008F9B", "A0A5A9")),
    ShockAbsorber("731", R.string.shock_variant_new_normal, listOf("731c08", "731c09"), 6.5, R.string.shock_spring_new_normal, 2, false, null, R.drawable.render_shock_731nn, listOf("A0A5A9", "05131D")),
    ShockAbsorber("731", R.string.shock_variant_old_hard, listOf("731c03", "731c04"), 6.5, R.string.shock_spring_old_hard, 3, false, 1100, R.drawable.render_shock_731oh, listOf("C91A09", "F2CD37", "FFFFFF")),
    ShockAbsorber("731", R.string.shock_variant_new_hard, listOf("731c07", "731c10"), 6.5, R.string.shock_spring_new_hard, 3, false, null, R.drawable.render_shock_731nh, listOf("05131D", "C91A09", "F2CD37", "582A12")),
    ShockAbsorber("79717", null, listOf("79717c01"), 9.0, R.string.shock_spring_internal, 0, false, null, R.drawable.render_shock_79717, listOf("0055BF", "C91A09", "F2CD37", "05131D")),
    ShockAbsorber("2909", null, listOf("2909c01", "2909c02", "2909c03"), 9.5, R.string.shock_spring_2909, 0, false, null, R.drawable.render_shock_2909, listOf("F2CD37", "05131D", "6D6E5C")),
    ShockAbsorber("95292", null, listOf("95292c01"), 9.5, R.string.shock_spring_extra_hard, 4, false, 1200, R.drawable.render_shock_95292, listOf("F2CD37")),
    ShockAbsorber("32181", null, listOf("32181c02", "32181c03", "32181c04", "32181c05"), 10.0, R.string.shock_spring_32181, 0, true, null, R.drawable.render_shock_32181, listOf("FCFCFC", "AEEFEC")),
    ShockAbsorber("65151", null, listOf("65151c01", "65151c02"), 11.0, R.string.shock_spring_internal, 4, false, 3200, R.drawable.render_shock_65151, listOf("AA7F2E", "05131D", "A0A5A9")),
    ShockAbsorber("48912", null, listOf("48912c01"), 11.5, R.string.shock_spring_internal, 0, false, null, R.drawable.render_shock_48912, listOf("F2CD37", "6C6E68")),
    ShockAbsorber("7165", null, listOf("7165c01"), 14.0, R.string.shock_spring_internal, 0, false, null, R.drawable.render_shock_7165, listOf("A0A5A9")),
    ShockAbsorber("69633", null, listOf("69633c01"), 18.0, R.string.shock_spring_internal, 0, false, null, R.drawable.render_shock_69633, listOf("AA7F2E", "3E3C39"))
)

private fun lengthLabel(l: Double) = if (l % 1.0 == 0.0) "${l.toInt()}L" else "${l}L"

@Composable
fun ShocksToolScreen(onBack: () -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    ToolPage(stringResource(R.string.tools_shocks), onBack) {
        SegmentedTabs(
            listOf(stringResource(R.string.shocks_tab_list), stringResource(R.string.shocks_tab_mounting)),
            tab, { tab = it },
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        when (tab) {
            0 -> ShocksListTab()
            else -> MountingTab()
        }
    }
}

@Composable
private fun ShocksListTab() {
    var length by rememberSaveable { mutableStateOf<Double?>(null) }
    var dampedOnly by rememberSaveable { mutableStateOf(false) }
    val lengths = shockAbsorbers.map { it.length }.distinct().sorted()
    val shown = shockAbsorbers.filter { (length == null || it.length == length) && (!dampedOnly || it.damped) }
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item { LiftChip(stringResource(R.string.shocks_all), length == null && !dampedOnly, { length = null; dampedOnly = false }) }
        item { LiftChip(stringResource(R.string.shocks_damped), dampedOnly, { dampedOnly = !dampedOnly }) }
        items(lengths) { l -> LiftChip(lengthLabel(l), length == l, { length = if (length == l) null else l }) }
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 16.dp + LocalBottomBarSpace.current),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { Text(stringResource(R.string.shocks_note), style = LiftTheme.type.caption, color = LiftTheme.colors.muted, modifier = Modifier.padding(horizontal = 4.dp)) }
        items(shown, key = { "${it.name}_${it.variant}" }) { s -> ShockCard(s) }
    }
}

@Composable
private fun ShockCard(s: ShockAbsorber) {
    val c = LiftTheme.colors
    LiftCard(Modifier.fillMaxWidth(), padding = 12.dp) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(72.dp).clip(LiftShapes.small).background(c.picturePlate), contentAlignment = Alignment.Center) {
                Image(painterResource(s.imageRes), contentDescription = s.name, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(6.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(if (s.variant != null) "${s.name} · ${stringResource(s.variant)}" else s.name, style = LiftTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = c.text, modifier = Modifier.weight(1f))
                    Tag(lengthLabel(s.length))
                    if (s.damped) Tag(stringResource(R.string.shocks_damped))
                }
                Text(stringResource(R.string.shocks_spring, stringResource(s.spring)), style = LiftTheme.type.caption, color = c.text)
                if (s.stiffness > 0) StiffnessBar(s.stiffness)
                if (s.maxLoad != null) Text(stringResource(R.string.shocks_max_load, s.maxLoad), style = LiftTheme.type.caption, color = c.text)
                Text(stringResource(R.string.shocks_bricklink, s.blIds.joinToString(", ")), style = LiftTheme.type.caption, color = c.muted)
                ColourDots(s.colors)
            }
        }
    }
}

@Composable
private fun StiffnessBar(level: Int) {
    val c = LiftTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.shocks_stiffness), style = LiftTheme.type.caption, color = c.muted)
        repeat(4) { i ->
            Box(Modifier.width(18.dp).height(6.dp).clip(LiftShapes.pill).background(if (i < level) LiftTheme.accent else c.card2))
        }
    }
}

@Composable
private fun Tag(text: String) {
    Text(
        text,
        style = LiftTheme.type.caption.copy(fontWeight = FontWeight.SemiBold),
        color = LiftTheme.accentInk,
        modifier = Modifier.clip(LiftShapes.pill).background(LiftTheme.colors.card2).padding(horizontal = 10.dp, vertical = 3.dp)
    )
}

@Composable
private fun MountingTab() {
    val c = LiftTheme.colors
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 16.dp + LocalBottomBarSpace.current),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { SectionLabel(stringResource(R.string.mount_rules_section), Modifier.padding(start = 4.dp)) }
        item {
            LiftCard(Modifier.fillMaxWidth(), padding = 12.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SchemePicture("mount_rules_good", stringResource(R.string.mount_rules_good))
                    MountRule(LiftIcons.Check, c.connected, R.string.mount_rules_good)
                    SchemePicture("mount_rules_bad", stringResource(R.string.mount_rules_bad))
                    MountRule(LiftIcons.X, c.error, R.string.mount_rules_bad)
                    MountRule(LiftIcons.Info, c.muted, R.string.mount_rules_free)
                    MountRule(LiftIcons.Info, c.muted, R.string.mount_rules_angle)
                }
            }
        }
    }
}

@Composable
private fun MountRule(icon: ImageVector, tint: Color, text: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Text(stringResource(text), style = LiftTheme.type.caption, color = LiftTheme.colors.text, modifier = Modifier.weight(1f))
    }
}
