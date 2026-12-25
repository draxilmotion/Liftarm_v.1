package com.draxilmotion.liftarm.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.draxilmotion.liftarm.R
import com.draxilmotion.liftarm.ui.design.LiftCard
import com.draxilmotion.liftarm.ui.design.LiftIcons
import com.draxilmotion.liftarm.ui.design.LocalBottomBarSpace
import com.draxilmotion.liftarm.ui.theme.LiftSection
import com.draxilmotion.liftarm.ui.theme.LiftShapes
import com.draxilmotion.liftarm.ui.theme.LiftTheme
import com.draxilmotion.liftarm.ui.theme.LocalLiftSection

@Composable
fun ToolsScreen(onNavigateToTool: (String) -> Unit) {
    val tools = listOf(
        ToolEntry(R.string.tools_gears, R.string.tools_gears_sub, LiftIcons.Gears, "tools_gears"),
        ToolEntry(R.string.tools_motors, R.string.tools_motors_sub, LiftIcons.Motor, "tools_motors"),
        ToolEntry(R.string.tools_angles, R.string.tools_angles_sub, LiftIcons.Angle, "tools_angles"),
        ToolEntry(R.string.tools_wheels, R.string.tools_wheels_sub, LiftIcons.Tire, "tools_wheels"),
        ToolEntry(R.string.tools_colors, R.string.tools_colors_sub, LiftIcons.Palette, "tools_colors"),
        ToolEntry(R.string.tools_shocks, R.string.tools_shocks_sub, LiftIcons.Spring, "tools_shocks"),
        ToolEntry(R.string.tools_gear_catalog, R.string.tools_gear_catalog_sub, LiftIcons.Gear, "tools_gear_catalog"),
        ToolEntry(R.string.tools_pneumatics, R.string.tools_pneumatics_sub, LiftIcons.Pneumatic, "tools_pneumatics"),
        ToolEntry(R.string.tools_ai, R.string.tools_ai_sub, LiftIcons.Bulb, "tools_ai"),
        ToolEntry(R.string.tools_mechanisms, R.string.tools_mechanisms_sub, LiftIcons.Mech, "tools_mechanisms")
    )
    CompositionLocalProvider(LocalLiftSection provides LiftSection.Tools) {
        val c = LiftTheme.colors
        LazyColumn(
            modifier = Modifier.fillMaxSize().background(c.bg).statusBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 16.dp + LocalBottomBarSpace.current),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Box(Modifier.fillMaxWidth().height(44.dp), contentAlignment = Alignment.CenterStart) {
                    Text(stringResource(R.string.tools_title), style = LiftTheme.type.title, color = c.text)
                }
            }
            items(tools) { tool -> ToolRow(tool) { onNavigateToTool(tool.route) } }
        }
    }
}

@Composable
private fun ToolRow(tool: ToolEntry, onClick: () -> Unit) {
    val c = LiftTheme.colors
    LiftCard(Modifier.fillMaxWidth(), onClick = onClick, padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(48.dp).clip(LiftShapes.small).background(LiftTheme.accent.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                Icon(tool.icon, contentDescription = null, tint = LiftTheme.accentInk, modifier = Modifier.size(24.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(stringResource(tool.title), style = LiftTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = c.text)
                Text(stringResource(tool.subtitle), style = LiftTheme.type.caption, color = c.muted)
            }
            Icon(LiftIcons.Right, contentDescription = null, tint = c.muted, modifier = Modifier.size(20.dp))
        }
    }
}

private data class ToolEntry(val title: Int, val subtitle: Int, val icon: ImageVector, val route: String)

val liftarmCombos = mapOf(
    Pair(1, 0) to listOf(Pair(8, 8)),
    Pair(2, 0) to listOf(Pair(20, 12), Pair(18, 14), Pair(16, 16), Pair(24, 8)),
    Pair(3, 0) to listOf(Pair(24, 24), Pair(28, 20), Pair(36, 12), Pair(40, 8)),
    Pair(4, 0) to listOf(Pair(32, 32), Pair(40, 24), Pair(48, 16), Pair(56, 8)),
    Pair(5, 0) to listOf(Pair(40, 40), Pair(44, 36), Pair(56, 24), Pair(60, 20), Pair(64, 16)),

    Pair(1, 1) to listOf(Pair(12, 12), Pair(16, 8), Pair(14, 8)),
    Pair(2, 1) to listOf(Pair(20, 16)),
    Pair(2, 2) to listOf(Pair(24, 24), Pair(28, 20), Pair(32, 16), Pair(28, 18)),
    Pair(3, 1) to listOf(Pair(28, 24), Pair(32, 20), Pair(40, 12), Pair(36, 14)),
    Pair(3, 2) to listOf(Pair(32, 24), Pair(28, 28), Pair(40, 16), Pair(40, 18)),
    Pair(3, 3) to listOf(Pair(36, 32), Pair(40, 28), Pair(48, 20)),
    Pair(4, 1) to listOf(Pair(36, 28), Pair(40, 24), Pair(48, 16)),
    Pair(4, 2) to listOf(Pair(40, 32), Pair(36, 36), Pair(56, 12)),
    Pair(4, 3) to listOf(Pair(44, 36), Pair(40, 40), Pair(56, 24)),
    Pair(5, 1) to listOf(Pair(44, 36), Pair(40, 40), Pair(56, 24)),
    Pair(5, 2) to listOf(Pair(48, 36), Pair(44, 40), Pair(60, 24)),
    Pair(5, 3) to listOf(Pair(48, 44), Pair(56, 36), Pair(64, 28)),
    Pair(5, 4) to listOf(Pair(56, 44), Pair(52, 48), Pair(64, 36)),
    Pair(5, 5) to listOf(Pair(60, 52), Pair(56, 56), Pair(64, 48))
)

val brickCombos = mapOf(
    Pair(1, 0) to listOf(Pair(8, 8)),
    Pair(2, 0) to listOf(Pair(16, 16), Pair(14, 18), Pair(12, 20), Pair(8, 24)),
    Pair(3, 0) to listOf(Pair(24, 24), Pair(20, 28), Pair(12, 36), Pair(8, 40)),
    Pair(0, 1) to listOf(Pair(12, 8)),
    Pair(1, 1) to listOf(Pair(12, 12), Pair(16, 8)),
    Pair(2, 1) to listOf(Pair(20, 16), Pair(24, 12), Pair(28, 8)),
    Pair(0, 2) to listOf(Pair(20, 16), Pair(24, 12), Pair(28, 8)),
    Pair(1, 2) to listOf(Pair(20, 20), Pair(24, 16), Pair(28, 12)),
    Pair(2, 2) to listOf(Pair(24, 24), Pair(28, 20), Pair(32, 16), Pair(36, 12), Pair(40, 8))
)
