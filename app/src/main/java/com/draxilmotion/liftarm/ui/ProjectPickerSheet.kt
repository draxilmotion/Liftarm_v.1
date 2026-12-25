package com.draxilmotion.liftarm.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.draxilmotion.liftarm.R
import com.draxilmotion.liftarm.data.Project
import com.draxilmotion.liftarm.ui.design.LiftIcons
import com.draxilmotion.liftarm.ui.design.LiftSearchField
import com.draxilmotion.liftarm.ui.design.PillButton
import com.draxilmotion.liftarm.ui.design.PillStyle
import com.draxilmotion.liftarm.ui.design.RoundIconButton
import com.draxilmotion.liftarm.ui.theme.LiftShapes
import com.draxilmotion.liftarm.ui.theme.LiftTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiftSheet(title: String, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    val c = LiftTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = c.card,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { Box(Modifier.padding(top = 10.dp, bottom = 6.dp).size(width = 36.dp, height = 4.dp).clip(CircleShape).background(c.muted.copy(alpha = 0.5f))) }
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = LiftTheme.type.screenTitle, color = c.text, modifier = Modifier.weight(1f))
                RoundIconButton(LiftIcons.X, stringResource(R.string.online_close), onClick = onDismiss, size = 40.dp)
            }
            content()
        }
    }
}

@Composable
fun ProjectPickerSheet(title: String, projects: List<Project>, onDismiss: () -> Unit, onSave: (Long) -> Unit, onCreateNew: (String) -> Unit) {
    var creating by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    LiftSheet(if (creating) stringResource(R.string.picker_new_project) else title, onDismiss) {
        if (creating) {
            LiftSearchField(name, { name = it }, stringResource(R.string.projects_name_hint), icon = LiftIcons.Pencil)
            PillButton(stringResource(R.string.picker_create_and_save), { if (name.isNotBlank()) onCreateNew(name.trim()) }, enabled = name.isNotBlank(), modifier = Modifier.fillMaxWidth(), height = 52.dp)
            PillButton(stringResource(R.string.picker_back_to_list), { creating = false }, style = PillStyle.Secondary, modifier = Modifier.fillMaxWidth())
        } else {
            LazyColumn(Modifier.heightIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item { SheetRow(LiftIcons.Plus, stringResource(R.string.picker_new_project_row), accent = true) { creating = true } }
                items(projects) { p -> SheetRow(LiftIcons.Projects, p.name) { onSave(p.id) } }
            }
        }
    }
}

@Composable
fun SheetRow(icon: ImageVector, text: String, accent: Boolean = false, onClick: () -> Unit) {
    val c = LiftTheme.colors
    Row(
        Modifier.fillMaxWidth().clip(LiftShapes.card).background(if (accent) LiftTheme.accent.copy(alpha = 0.14f) else c.card2).clickable(onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(icon, contentDescription = null, tint = if (accent) LiftTheme.accentInk else c.muted, modifier = Modifier.size(20.dp))
        Text(text, style = LiftTheme.type.body.copy(fontWeight = if (accent) FontWeight.SemiBold else FontWeight.Normal), color = if (accent) LiftTheme.accentInk else c.text)
    }
}
