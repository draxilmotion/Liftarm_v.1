package com.draxilmotion.liftarm.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.draxilmotion.liftarm.R
import com.draxilmotion.liftarm.ui.MarkdownContent
import com.draxilmotion.liftarm.ui.ProjectPickerSheet
import com.draxilmotion.liftarm.ui.ProjectViewModel
import com.draxilmotion.liftarm.ui.RebrickableViewModel
import com.draxilmotion.liftarm.ui.design.LiftCard
import com.draxilmotion.liftarm.ui.design.LiftIcons
import com.draxilmotion.liftarm.ui.design.LocalBottomBarSpace
import com.draxilmotion.liftarm.ui.design.PillButton
import com.draxilmotion.liftarm.ui.design.PillStyle
import com.draxilmotion.liftarm.ui.theme.LiftShapes
import com.draxilmotion.liftarm.ui.theme.LiftTheme

@Composable
fun AiIdeasToolScreen(
    viewModel: RebrickableViewModel,
    projectViewModel: ProjectViewModel,
    onBack: () -> Unit
) {
    val c = LiftTheme.colors
    var instruction by rememberSaveable { mutableStateOf("") }
    val userParts by projectViewModel.userParts.collectAsState()
    val cooldown by viewModel.cooldownSeconds.collectAsState()
    val used by viewModel.aiUsageCount.collectAsState()
    val limitReached = used >= 3

    ToolPage(stringResource(R.string.tools_ai), onBack) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 16.dp + LocalBottomBarSpace.current),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    Modifier.fillMaxWidth().clip(LiftShapes.pill).background(LiftTheme.accent.copy(alpha = 0.12f))
                        .border(1.dp, LiftTheme.accent.copy(alpha = 0.45f), LiftShapes.pill).padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(LiftIcons.Spark, contentDescription = null, tint = LiftTheme.accentInk, modifier = Modifier.size(20.dp))
                    Text(stringResource(R.string.ai_powered_by), style = LiftTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = c.text)
                }
            }
            item { Text(stringResource(R.string.ai_description), style = LiftTheme.type.caption, color = c.muted, modifier = Modifier.padding(horizontal = 4.dp)) }
            item {
                BasicTextField(
                    value = instruction, onValueChange = { instruction = it },
                    textStyle = LiftTheme.type.body.copy(color = c.text), cursorBrush = SolidColor(LiftTheme.accent),
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                    decorationBox = { inner ->
                        Box(
                            Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(26.dp)).background(c.card)
                                .border(1.dp, c.rim, RoundedCornerShape(26.dp)).padding(horizontal = 18.dp, vertical = 15.dp)
                        ) {
                            if (instruction.isEmpty()) Text(stringResource(R.string.hint_ai_instruction), style = LiftTheme.type.body, color = c.muted)
                            inner()
                        }
                    }
                )
            }
            item {
                Text(
                    if (limitReached) stringResource(R.string.ai_limit_reached) else stringResource(R.string.ai_requests_left, 3 - used),
                    style = LiftTheme.type.caption.copy(fontWeight = FontWeight.SemiBold),
                    color = if (limitReached) c.error else LiftTheme.accentInk,
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                PillButton(
                    text = when {
                        limitReached -> stringResource(R.string.ai_limit_button)
                        cooldown > 0 -> stringResource(R.string.ai_wait, cooldown)
                        else -> stringResource(R.string.action_generate)
                    },
                    onClick = { viewModel.getMocIdeas(instruction, userParts) },
                    icon = LiftIcons.Bulb,
                    enabled = !viewModel.isAiLoading && cooldown == 0 && !limitReached,
                    modifier = Modifier.fillMaxWidth(), height = 52.dp
                )
            }
            item { Text(stringResource(R.string.ai_mistakes), style = LiftTheme.type.caption, color = c.muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) }

            when {
                viewModel.isAiLoading && viewModel.aiIdeas.isEmpty() -> items(3) { IdeaSkeleton() }
                viewModel.aiIdeas.isNotEmpty() -> {
                    items(viewModel.aiIdeas) { idea -> IdeaCard(idea, projectViewModel) }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                            if (viewModel.isGeneratingMore) {
                                Box(Modifier.weight(1f).height(48.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(Modifier.size(24.dp), color = LiftTheme.accent) }
                            } else {
                                PillButton(
                                    if (cooldown > 0) stringResource(R.string.ai_wait, cooldown) else stringResource(R.string.ai_load_more),
                                    { viewModel.getMocIdeas("", userParts, isAppend = true) },
                                    style = PillStyle.Secondary, enabled = cooldown == 0, modifier = Modifier.weight(1f)
                                )
                            }
                            PillButton(stringResource(R.string.ai_clear), { viewModel.clearAiIdeas() }, style = PillStyle.Danger, modifier = Modifier.weight(1f))
                        }
                    }
                }
                viewModel.aiRawResponse != null -> item {
                    Text(
                        viewModel.aiRawResponse!!, style = LiftTheme.type.body, color = c.error,
                        modifier = Modifier.fillMaxWidth().clip(LiftShapes.card).background(c.error.copy(alpha = 0.10f)).padding(16.dp)
                    )
                }
                else -> item {
                    Text(stringResource(R.string.ai_empty), style = LiftTheme.type.body, color = c.muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 24.dp))
                }
            }
        }
    }
}

@Composable
private fun IdeaCard(idea: String, projectViewModel: ProjectViewModel) {
    var showSave by remember { mutableStateOf(false) }
    LiftCard(Modifier.fillMaxWidth(), padding = 18.dp) {
        MarkdownContent(content = idea)
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.End) {
            PillButton(stringResource(R.string.ai_save_to_project), { showSave = true }, icon = LiftIcons.Plus, height = 40.dp)
        }
    }
    if (showSave) {
        val projects by projectViewModel.allProjects.collectAsState()
        val context = androidx.compose.ui.platform.LocalContext.current
        ProjectPickerSheet(
            title = stringResource(R.string.ai_save_title),
            projects = projects,
            onDismiss = { showSave = false },
            onSave = { id ->
                projectViewModel.addAiIdea(id, idea)
                showSave = false
                val name = projects.find { it.id == id }?.name ?: ""
                com.draxilmotion.liftarm.ui.design.LiftNotice.show(context.getString(R.string.ai_saved_to, name), com.draxilmotion.liftarm.ui.design.LiftNotice.Kind.SUCCESS, long = true)
            },
            onCreateNew = { name ->
                projectViewModel.addProject(name, aiIdea = idea)
                showSave = false
                com.draxilmotion.liftarm.ui.design.LiftNotice.show(context.getString(R.string.ai_project_created, name), com.draxilmotion.liftarm.ui.design.LiftNotice.Kind.SUCCESS, long = true)
            }
        )
    }
}

@Composable
private fun IdeaSkeleton() {
    val bar = LiftTheme.colors.card2
    LiftCard(Modifier.fillMaxWidth(), padding = 18.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.fillMaxWidth(0.6f).height(20.dp).clip(LiftShapes.pill).background(bar))
            Box(Modifier.fillMaxWidth().height(12.dp).clip(LiftShapes.pill).background(bar))
            Box(Modifier.fillMaxWidth(0.9f).height(12.dp).clip(LiftShapes.pill).background(bar))
            Box(Modifier.fillMaxWidth(0.7f).height(12.dp).clip(LiftShapes.pill).background(bar))
        }
    }
}

