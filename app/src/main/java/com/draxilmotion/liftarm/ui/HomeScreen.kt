package com.draxilmotion.liftarm.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.draxilmotion.liftarm.R
import com.draxilmotion.liftarm.ui.design.LiftIcons
import com.draxilmotion.liftarm.ui.design.RoundIconButton
import com.draxilmotion.liftarm.ui.theme.LiftSection
import com.draxilmotion.liftarm.ui.theme.LiftShapes
import com.draxilmotion.liftarm.ui.theme.LiftTheme

@Composable
fun HomeScreen(
    onOpenCollection: () -> Unit,
    onOpenTools: () -> Unit,
    onOpenProjects: () -> Unit,
    onOpenRc: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val c = LiftTheme.colors
    Column(
        Modifier.fillMaxSize().background(c.bg).verticalScroll(rememberScrollState())
            .statusBarsPadding().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.home_title), style = LiftTheme.type.title, color = c.text, modifier = Modifier.weight(1f))
            RoundIconButton(LiftIcons.Gear, contentDescription = stringResource(R.string.home_settings), onClick = onOpenSettings)
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionStrip(LiftSection.Collection, LiftIcons.Collection, stringResource(R.string.nav_collection), stringResource(R.string.home_collection_sub), onOpenCollection)
            SectionStrip(LiftSection.Tools, LiftIcons.Tools, stringResource(R.string.nav_tools), stringResource(R.string.home_tools_sub), onOpenTools)
            SectionStrip(LiftSection.Projects, LiftIcons.Projects, stringResource(R.string.nav_projects), stringResource(R.string.home_projects_sub), onOpenProjects)
            SectionStrip(LiftSection.Rc, LiftIcons.Rc, stringResource(R.string.home_rc_title), stringResource(R.string.home_rc_sub), onOpenRc)
        }
        Spacer(Modifier.height(16.dp + com.draxilmotion.liftarm.ui.design.LocalBottomBarSpace.current))
    }
}

@Composable
private fun SectionStrip(section: LiftSection, icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    val c = LiftTheme.colors
    val ink = section.ink(c.isDark)
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) 0.97f else 1f, tween(120), label = "strip")
    Row(
        Modifier.fillMaxWidth().scale(s)
            .clip(LiftShapes.card)
            .background(section.fill.copy(alpha = 0.10f))
            .border(1.dp, section.fill.copy(alpha = 0.38f), LiftShapes.card)
            .clickable(interactionSource = src, indication = null, role = Role.Button, onClick = onClick)
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(Modifier.size(48.dp).clip(LiftShapes.small).background(section.fill.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(26.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = LiftTheme.type.body.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold), color = c.text)
            Text(subtitle, style = LiftTheme.type.caption, color = c.muted)
        }
        Icon(LiftIcons.Right, contentDescription = null, tint = ink, modifier = Modifier.size(20.dp))
    }
}
