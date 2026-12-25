package com.draxilmotion.liftarm.ui.tools

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.draxilmotion.liftarm.R
import com.draxilmotion.liftarm.ui.ProjectPickerSheet
import com.draxilmotion.liftarm.ui.ProjectViewModel
import com.draxilmotion.liftarm.ui.design.LiftCard
import com.draxilmotion.liftarm.ui.design.LiftNotice
import com.draxilmotion.liftarm.ui.design.PillButton
import com.draxilmotion.liftarm.ui.design.LiftIcons
import com.draxilmotion.liftarm.ui.design.LiftMotion
import com.draxilmotion.liftarm.ui.design.LocalBottomBarSpace
import com.draxilmotion.liftarm.ui.design.SectionLabel
import com.draxilmotion.liftarm.ui.theme.LiftShapes
import com.draxilmotion.liftarm.ui.theme.LiftTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private fun categoryIcon(id: String): ImageVector = when (id) {
    "differentials" -> LiftIcons.Diff
    "gearboxes" -> LiftIcons.Shift
    "steering" -> LiftIcons.Steer
    "suspension" -> LiftIcons.Spring
    "engines" -> LiftIcons.Speedo
    else -> LiftIcons.Mech
}

@Composable
fun MechanismsToolScreen(onBack: () -> Unit, projectViewModel: ProjectViewModel, initialMechanismId: String? = null) {
    val context = LocalContext.current
    val lang = mechanismLanguage()
    val index by produceState<MechanismsIndex?>(initialValue = null) {
        value = withContext(Dispatchers.IO) { MechanismRepository.index(context) }
    }
    var categoryId by rememberSaveable { mutableStateOf<String?>(null) }
    var mechanismId by rememberSaveable { mutableStateOf(initialMechanismId) }
    var addToProject by remember { mutableStateOf<Mechanism?>(null) }

    val data = index
    val category = data?.categories?.find { it.id == categoryId }
    val mechanism = data?.mechanisms?.find { it.id == mechanismId }

    val goBack: () -> Unit = {
        when {
            mechanismId != null && initialMechanismId != null -> onBack()
            mechanismId != null -> mechanismId = null
            categoryId != null -> categoryId = null
            else -> onBack()
        }
    }
    BackHandler(onBack = goBack)

    val title = when {
        mechanism != null -> mechanism.title(lang)
        category != null -> category.title(lang)
        else -> stringResource(R.string.tools_mechanisms)
    }

    val page = MechPage(categoryId, mechanismId)

    ToolPage(title, goBack) {
        if (data == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = LiftTheme.accent) }
        } else {
            AnimatedContent(
                targetState = page,
                transitionSpec = {
                    if (targetState.level > initialState.level) LiftMotion.deeperEnter() togetherWith LiftMotion.deeperExit()
                    else LiftMotion.backEnter() togetherWith LiftMotion.backExit()
                },
                label = "mechanismsLevel"
            ) { p ->
                val pageMechanism = data.mechanisms.find { it.id == p.mechanismId }
                when {
                    pageMechanism != null -> MechanismDetail(pageMechanism, lang) { addToProject = pageMechanism }
                    p.categoryId != null -> MechanismList(data.mechanisms.filter { it.categoryId == p.categoryId }, lang) { mechanismId = it.id }
                    else -> CategoryList(data, lang) { categoryId = it.id }
                }
            }
        }
    }
    addToProject?.let { mech ->
        val projects by projectViewModel.allProjects.collectAsState()
        ProjectPickerSheet(
            title = stringResource(R.string.mech_add_title),
            projects = projects,
            onDismiss = { addToProject = null },
            onSave = { id ->
                projectViewModel.addMechanism(id, mech.id)
                addToProject = null
                val name = projects.find { it.id == id }?.name ?: ""
                LiftNotice.show(context.getString(R.string.mech_added_to, name), LiftNotice.Kind.SUCCESS, long = true)
            },
            onCreateNew = { name ->
                projectViewModel.addProject(name, mechanismId = mech.id)
                addToProject = null
                LiftNotice.show(context.getString(R.string.mech_project_created, name), LiftNotice.Kind.SUCCESS, long = true)
            }
        )
    }
}

@Composable
private fun CategoryList(data: MechanismsIndex, lang: String, onOpen: (MechCategory) -> Unit) {
    val c = LiftTheme.colors
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 16.dp + LocalBottomBarSpace.current),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(data.categories, key = { it.id }) { cat ->
            val count = data.mechanisms.count { it.categoryId == cat.id }
            LiftCard(Modifier.fillMaxWidth(), onClick = { onOpen(cat) }, padding = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(Modifier.size(48.dp).clip(LiftShapes.small).background(LiftTheme.accent.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                        Icon(categoryIcon(cat.id), contentDescription = null, tint = LiftTheme.accentInk, modifier = Modifier.size(24.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(cat.title(lang), style = LiftTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = c.text)
                        Text(pluralStringResource(R.plurals.mech_count, count, count), style = LiftTheme.type.caption, color = c.muted)
                    }
                    Icon(LiftIcons.Right, contentDescription = null, tint = c.muted, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun MechanismList(list: List<Mechanism>, lang: String, onOpen: (Mechanism) -> Unit) {
    val c = LiftTheme.colors
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 16.dp + LocalBottomBarSpace.current),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(list, key = { it.id }) { item ->
            LiftCard(Modifier.fillMaxWidth(), onClick = { onOpen(item) }, padding = 16.dp) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(item.title(lang), style = LiftTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = c.text, modifier = Modifier.weight(1f))
                    Icon(LiftIcons.Right, contentDescription = null, tint = c.muted, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun MechanismDetail(item: Mechanism, lang: String, onAddToProject: () -> Unit) {
    val c = LiftTheme.colors
    val context = LocalContext.current
    val parts by produceState<List<PartRow>>(initialValue = emptyList(), item.id) {
        value = if (item.hasModel) withContext(Dispatchers.IO) { MechanismRepository.loadParts(context, item.id) } else emptyList()
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 16.dp + LocalBottomBarSpace.current),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ModelCard(item)
        PillButton(stringResource(R.string.mech_add_to_project), onAddToProject, modifier = Modifier.fillMaxWidth(), icon = LiftIcons.Plus, height = 44.dp)
        val hasText = !item.what.isBlank() || !item.how.isBlank() || !item.whereUsed.isBlank()
        if (!hasText) {
            Text(stringResource(R.string.mech_desc_soon), style = LiftTheme.type.body, color = c.muted)
        } else {
            Section(stringResource(R.string.mech_what), item.what.pick(lang))
            Section(stringResource(R.string.mech_how), item.how.pick(lang))
            Section(stringResource(R.string.mech_where), item.whereUsed.pick(lang))
        }
        if (parts.isNotEmpty()) {
            SectionLabel(stringResource(R.string.mech_parts, parts.sumOf { it.qty }), Modifier.padding(top = 4.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                parts.forEach { part -> PartRowView(item.id, part) }
            }
        }
    }
}

@Composable
private fun ModelCard(item: Mechanism) {
    val context = LocalContext.current
    val shape = LiftShapes.card
    val pageColor = LiftTheme.colors.bg
    val cardColor = LiftTheme.colors.card
    val radiusPx = with(LocalDensity.current) { 24.dp.toPx() }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .background(cardColor, shape)

            .drawWithContent {
                drawContent()
                val corners = Path().apply {
                    fillType = PathFillType.EvenOdd
                    addRect(Rect(-1f, -1f, size.width + 1f, size.height + 1f))
                    addRoundRect(RoundRect(Rect(0f, 0f, size.width, size.height), CornerRadius(radiusPx, radiusPx)))
                }
                drawPath(corners, pageColor)
            },
        contentAlignment = Alignment.Center
    ) {
        if (item.hasModel) {
            val loaded by produceState<Pair<Boolean, GlbModel?>>(initialValue = Pair(false, null), item.id) {
                val model = withContext(Dispatchers.IO) { MechanismRepository.loadModel(context, item.id) }
                value = Pair(true, model)
            }
            val model = loaded.second
            if (model != null) {
                ModelViewer(model = model, modifier = Modifier.fillMaxSize())
            } else if (loaded.first) {
                Text(
                    stringResource(R.string.mech_model_failed),
                    style = LiftTheme.type.body, color = LiftTheme.colors.error
                )
            } else {
                CircularProgressIndicator(color = LiftTheme.accent)
            }
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(LiftIcons.Layers, contentDescription = null, modifier = Modifier.size(48.dp), tint = LiftTheme.accentInk)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    stringResource(R.string.mech_model_soon),
                    style = LiftTheme.type.body, color = LiftTheme.colors.muted
                )
            }
        }
    }
}

@Composable
private fun PartRowView(mechanismId: String, part: PartRow) {
    val c = LiftTheme.colors
    val context = LocalContext.current
    val picture by produceState<ImageBitmap?>(initialValue = null, mechanismId, part.ldrawId, part.ldrawColorId) {
        value = withContext(Dispatchers.IO) { MechanismRepository.loadPartImage(context, part) }
    }
    LiftCard(Modifier.fillMaxWidth(), padding = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(64.dp).clip(LiftShapes.small).background(c.picturePlate), contentAlignment = Alignment.Center) {
                val bitmap = picture
                if (bitmap != null) {
                    Image(bitmap = bitmap, contentDescription = part.name, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(4.dp))
                } else {
                    Box(Modifier.size(18.dp).background(MechanismRepository.ldrawColor(part.ldrawColorId), CircleShape))
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(part.name, style = LiftTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (part.colorName.isNotBlank()) Text(part.colorName, style = LiftTheme.type.caption, color = c.muted)
            }
            Text("×${part.qty}", style = LiftTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = c.text)
        }
    }
}

@Composable
private fun Section(heading: String, text: String) {
    if (text.isBlank()) return
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SectionLabel(heading)
        Text(text, style = LiftTheme.type.body, color = LiftTheme.colors.text)
    }
}

private data class MechPage(val categoryId: String?, val mechanismId: String?) {
    val level: Int get() = when { mechanismId != null -> 2; categoryId != null -> 1; else -> 0 }
}
