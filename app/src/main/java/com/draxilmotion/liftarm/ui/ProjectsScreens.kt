package com.draxilmotion.liftarm.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import coil.request.ImageRequest
import com.draxilmotion.liftarm.R
import com.draxilmotion.liftarm.data.ChecklistItem
import com.draxilmotion.liftarm.data.Project
import com.draxilmotion.liftarm.data.ProjectMedia
import com.draxilmotion.liftarm.data.ProjectNote
import com.draxilmotion.liftarm.ui.design.BeamProgress
import com.draxilmotion.liftarm.ui.design.LiftCard
import com.draxilmotion.liftarm.ui.design.LiftChip
import com.draxilmotion.liftarm.ui.design.LiftDialog
import com.draxilmotion.liftarm.ui.design.LiftIcons
import com.draxilmotion.liftarm.ui.design.LiftSearchField
import com.draxilmotion.liftarm.ui.design.LocalBottomBarSpace
import com.draxilmotion.liftarm.ui.design.PillButton
import com.draxilmotion.liftarm.ui.design.PillStyle
import com.draxilmotion.liftarm.ui.design.RoundIconButton
import com.draxilmotion.liftarm.ui.design.SectionLabel
import com.draxilmotion.liftarm.ui.tools.MechanismRepository
import com.draxilmotion.liftarm.ui.tools.mechanismIdOf
import com.draxilmotion.liftarm.ui.tools.title
import com.draxilmotion.liftarm.ui.tools.mechanismLanguage
import com.draxilmotion.liftarm.ui.design.SegmentedTabs
import com.draxilmotion.liftarm.ui.theme.LiftSection
import com.draxilmotion.liftarm.ui.theme.LiftShapes
import com.draxilmotion.liftarm.ui.theme.LiftTheme
import com.draxilmotion.liftarm.ui.theme.LocalLiftSection
import com.draxilmotion.liftarm.util.ProjectExportManager
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

val ProjectStages = listOf(
    "Planning", "In progress", "Components ready", "Waiting for parts", "Waiting", "Blocked by other",
    "Completed", "On display", "Stored", "Waiting for disassembly", "Instruction in progress", "3d model in progress"
)

@Composable
internal fun stageColour(stage: String): Color {
    val dark = LiftTheme.colors.isDark
    val base = when (stage) {
        "Planning", "Waiting", "Stored" -> Color(0xFF4DA3FF)
        "In progress", "Blocked by other", "Waiting for disassembly" -> Color(0xFF3DDC97)
        "Components ready", "Completed", "Instruction in progress" -> Color(0xFFF5C400)
        "Waiting for parts", "On display", "3d model in progress" -> Color(0xFFFF9F43)
        else -> LiftTheme.colors.muted
    }

    return if (dark) base else Color(base.red * 0.62f, base.green * 0.62f, base.blue * 0.62f)
}

@Composable
internal fun StageTag(stage: String) {
    val colour = stageColour(stage)
    Box(
        Modifier.clip(LiftShapes.pill).background(colour.copy(alpha = 0.16f)).padding(horizontal = 10.dp, vertical = 3.dp)
    ) { Text(projectStageLabel(stage), style = LiftTheme.type.caption.copy(fontWeight = FontWeight.SemiBold), color = colour, maxLines = 1) }
}

private fun progressOf(checklist: List<ChecklistItem>): Float =
    if (checklist.isEmpty()) 0f else checklist.count { it.isCompleted }.toFloat() / checklist.size

@Composable
fun ProjectsLobbyScreen(viewModel: ProjectViewModel, onOpenProject: (Long) -> Unit) {
    CompositionLocalProvider(LocalLiftSection provides LiftSection.Projects) {
        val c = LiftTheme.colors
        val projects by viewModel.allProjects.collectAsState()
        var query by rememberSaveable { mutableStateOf("") }
        var stageFilter by rememberSaveable { mutableStateOf<String?>(null) }
        var showNew by remember { mutableStateOf(false) }
        val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let { viewModel.importProject(it) }
        }

        val usedStages = remember(projects) { ProjectStages.filter { s -> projects.any { it.stage == s } } }
        val shown = remember(projects, query, stageFilter) {
            projects.filter { p ->
                (stageFilter == null || p.stage == stageFilter) &&
                    (query.isBlank() || p.name.contains(query.trim(), true) || (p.comment ?: "").contains(query.trim(), true))
            }
        }

        Box(Modifier.fillMaxSize().background(c.bg)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().statusBarsPadding(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 96.dp + LocalBottomBarSpace.current),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.projects_title), style = LiftTheme.type.title, color = c.text, modifier = Modifier.weight(1f))
                        if (viewModel.importing) {
                            Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(Modifier.size(24.dp), color = LiftTheme.accent, strokeWidth = 2.5.dp) }
                        } else {
                            RoundIconButton(LiftIcons.Upload, stringResource(R.string.projects_import), onClick = { importLauncher.launch(ZipMimeTypes) })
                        }
                    }
                }
                item { LiftSearchField(query, { query = it }, stringResource(R.string.projects_search_hint), Modifier.padding(top = 4.dp)) }
                if (usedStages.size > 1 || stageFilter != null) item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item { LiftChip(stringResource(R.string.projects_filter_all), stageFilter == null, { stageFilter = null }) }
                        items(usedStages) { s -> LiftChip(projectStageLabel(s), stageFilter == s, { stageFilter = if (stageFilter == s) null else s }) }
                    }
                }
                when {
                    projects.isEmpty() -> item {
                        Column(
                            Modifier.fillMaxWidth().padding(top = 40.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(LiftIcons.Projects, contentDescription = null, tint = LiftTheme.accentInk, modifier = Modifier.size(40.dp))
                            Text(stringResource(R.string.projects_empty), style = LiftTheme.type.heading, color = c.text, textAlign = TextAlign.Center)
                            Text(stringResource(R.string.projects_empty_sub), style = LiftTheme.type.caption, color = c.muted, textAlign = TextAlign.Center)
                        }
                    }
                    shown.isEmpty() -> item {
                        Text(stringResource(R.string.collection_nothing_found), style = LiftTheme.type.body, color = c.muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 32.dp))
                    }
                    else -> items(shown, key = { it.id }) { project ->
                        ProjectCard(project, viewModel) { onOpenProject(project.id) }
                    }
                }
            }
            RoundIconButton(
                LiftIcons.Plus, stringResource(R.string.projects_new), onClick = { showNew = true },
                filled = true, size = 60.dp,
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = 16.dp + LocalBottomBarSpace.current)
            )
        }

        if (viewModel.importFailed) {
            LiftDialog(title = stringResource(R.string.projects_import_failed_title), onDismiss = { viewModel.importFailed = false }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(Modifier.size(48.dp).clip(CircleShape).background(c.error.copy(alpha = 0.14f)).border(1.5.dp, c.error, CircleShape), contentAlignment = Alignment.Center) {
                        Text("!", style = LiftTheme.type.title.copy(fontWeight = FontWeight.Bold), color = c.error)
                    }
                    Text(stringResource(R.string.projects_import_failed), style = LiftTheme.type.body, color = c.text, modifier = Modifier.weight(1f))
                }
                PillButton(stringResource(R.string.common_ok), { viewModel.importFailed = false }, height = 40.dp, modifier = Modifier.align(Alignment.End))
            }
        }

        if (showNew) {
            var name by remember { mutableStateOf("") }
            LiftDialog(title = stringResource(R.string.projects_new), onDismiss = { showNew = false }) {
                LiftSearchField(name, { name = it }, stringResource(R.string.projects_name_hint), icon = LiftIcons.Pencil)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.align(Alignment.End)) {
                    PillButton(stringResource(R.string.common_cancel), { showNew = false }, style = PillStyle.Secondary, height = 40.dp)
                    PillButton(stringResource(R.string.projects_create), {
                        if (name.isNotBlank()) { viewModel.addProject(name.trim()); showNew = false }
                    }, enabled = name.isNotBlank(), height = 40.dp)
                }
            }
        }
    }
}

@Composable
private fun ProjectCard(project: Project, viewModel: ProjectViewModel, onClick: () -> Unit) {
    val c = LiftTheme.colors
    val checklist by remember(project.id) { viewModel.getChecklist(project.id) }.collectAsState(emptyList())
    LiftCard(Modifier.fillMaxWidth(), onClick = onClick, padding = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            ProjectPicture(project.previewImageUrl ?: project.aiRenderUrl, Modifier.size(72.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(project.name, style = LiftTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (!project.comment.isNullOrBlank()) {
                    Text(project.comment, style = LiftTheme.type.caption, color = c.muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                StageTag(project.stage)
            }
            Icon(LiftIcons.Right, contentDescription = null, tint = c.muted, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(12.dp))
        BeamProgress(fraction = progressOf(checklist))
    }
}

@Composable
private fun ProjectPicture(url: String?, modifier: Modifier) {
    val c = LiftTheme.colors
    Box(modifier.clip(LiftShapes.small).background(c.picturePlate), contentAlignment = Alignment.Center) {
        if (url.isNullOrBlank()) {
            Icon(LiftIcons.Image, contentDescription = null, tint = Color(0xFF8A9099), modifier = Modifier.size(26.dp))
        } else {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current).data(url).crossfade(true).size(400, 400).build(),
                contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()
            )
        }
    }
}

internal const val COVER_MIN_RATIO = 0.8f
internal const val COVER_MAX_RATIO = 2f
private const val COVER_DEFAULT_RATIO = 1.6f

@Composable
private fun ProjectCover(url: String?, onClick: () -> Unit) {
    val c = LiftTheme.colors
    var ratio by remember(url) { mutableFloatStateOf(COVER_DEFAULT_RATIO) }
    Box(
        Modifier.fillMaxWidth().aspectRatio(ratio).clip(LiftShapes.card).background(c.picturePlate).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (url.isNullOrBlank()) {
            Icon(LiftIcons.Image, contentDescription = null, tint = Color(0xFF8A9099), modifier = Modifier.size(30.dp))
        } else {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current).data(url).crossfade(true).size(1200).build(),
                contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(),
                onState = { state ->
                    if (state is AsyncImagePainter.State.Success) {
                        val size = state.painter.intrinsicSize
                        if (size.width > 0f && size.height > 0f) ratio = (size.width / size.height).coerceIn(COVER_MIN_RATIO, COVER_MAX_RATIO)
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectPageScreen(project: Project, viewModel: ProjectViewModel, onBack: () -> Unit, onOpenMechanism: (String) -> Unit) {
    CompositionLocalProvider(LocalLiftSection provides LiftSection.Projects) {
        val c = LiftTheme.colors
        val context = LocalContext.current
        val checklist by remember(project.id) { viewModel.getChecklist(project.id) }.collectAsState(emptyList())
        val notes by remember(project.id) { viewModel.getNotes(project.id) }.collectAsState(emptyList())
        val media by remember(project.id) { viewModel.getMedia(project.id) }.collectAsState(emptyList())
        val progress = progressOf(checklist)
        val percent = (progress * 100).toInt()

        var tab by rememberSaveable(project.id) { mutableStateOf(0) }
        var mediaTab by rememberSaveable(project.id) { mutableStateOf(0) }
        var fullImage by remember { mutableStateOf<String?>(null) }
        var fullVideo by remember { mutableStateOf<String?>(null) }
        var showShare by remember { mutableStateOf(false) }
        var confirmDelete by remember { mutableStateOf(false) }
        var editName by remember { mutableStateOf(false) }
        var editDescription by remember { mutableStateOf(false) }
        var addLink by remember { mutableStateOf(false) }
        var newTask by remember { mutableStateOf("") }
        var newNote by remember { mutableStateOf("") }
        var pickMechanism by remember { mutableStateOf(false) }

        BackHandler(onBack = onBack)

        var tempUri by rememberSaveable { mutableStateOf<Uri?>(null) }
        var tempPath by rememberSaveable { mutableStateOf<String?>(null) }
        val previewPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            uri?.let { viewModel.setPreviewFromUri(project, it) }
        }
        val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
            val uri = tempUri
            if (ok && uri != null) viewModel.addMediaFromUris(project.id, listOf(uri), "photo", tempPath?.let(::File)) else tempPath?.let { File(it).delete() }
        }
        val videoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CaptureVideo()) { ok ->
            val uri = tempUri
            if (ok && uri != null) viewModel.addMediaFromUris(project.id, listOf(uri), "video", tempPath?.let(::File)) else tempPath?.let { File(it).delete() }
        }
        val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia()) { uris ->
            if (uris.isNotEmpty()) viewModel.addMediaFromUris(project.id, uris)
        }
        fun newCaptureUri(video: Boolean): Uri? = try {
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val dir = context.getExternalFilesDir(if (video) android.os.Environment.DIRECTORY_MOVIES else android.os.Environment.DIRECTORY_PICTURES)
            if (dir != null && !dir.exists()) dir.mkdirs()
            val file = File(dir, if (video) "VID_$stamp.mp4" else "JPEG_$stamp.jpg")
            tempPath = file.absolutePath
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        } catch (e: Exception) {
            com.draxilmotion.liftarm.ui.design.LiftNotice.show(context.getString(R.string.projects_camera_error, e.message ?: ""), com.draxilmotion.liftarm.ui.design.LiftNotice.Kind.ERROR)
            null
        }

        val links = media.filter { it.isLink() }
        val videos = media.filter { !it.isLink() && it.isVideo() }
        val photos = media.filter { !it.isLink() && !it.isVideo() }

        LazyColumn(
            modifier = Modifier.fillMaxSize().background(c.bg).statusBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 16.dp + LocalBottomBarSpace.current),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    RoundIconButton(LiftIcons.Back, stringResource(R.string.projects_back), onClick = onBack)
                    Text(
                        project.name, style = LiftTheme.type.screenTitle, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).clip(LiftShapes.small).clickable { editName = true }
                    )
                    RoundIconButton(LiftIcons.Share, stringResource(R.string.projects_share), onClick = { showShare = true })
                    DangerRoundButton(stringResource(R.string.projects_delete)) { confirmDelete = true }
                }
            }
            item {
                val cover = project.previewImageUrl ?: project.aiRenderUrl
                Box(Modifier.fillMaxWidth()) {
                    ProjectCover(cover) {
                        if (cover != null) fullImage = cover
                        else previewPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                    RoundIconButton(
                        LiftIcons.Pencil, stringResource(R.string.projects_change_photo),
                        onClick = { previewPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        size = 40.dp, modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp)
                    )
                }
            }
            item { StageSelector(project.stage) { viewModel.updateProject(project.copy(stage = it)) } }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SectionLabel(stringResource(R.string.projects_description))
                    Text(
                        project.comment?.takeIf { it.isNotBlank() } ?: stringResource(R.string.projects_add_description),
                        style = LiftTheme.type.body,
                        color = if (project.comment.isNullOrBlank()) c.muted else c.text,
                        modifier = Modifier.fillMaxWidth().clip(LiftShapes.small).clickable { editDescription = true }.padding(vertical = 2.dp)
                    )
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SectionLabel(stringResource(R.string.projects_progress), Modifier.weight(1f))
                        Text("$percent%", style = LiftTheme.type.caption.copy(fontWeight = FontWeight.SemiBold), color = LiftTheme.accentInk)
                    }
                    BeamProgress(fraction = progress)
                }
            }
            item {
                SegmentedTabs(
                    listOf(stringResource(R.string.projects_tab_media), stringResource(R.string.projects_tab_tasks), stringResource(R.string.projects_tab_notes)),
                    tab, { tab = it }
                )
            }

            when (tab) {
                0 -> {
                    item {
                        SegmentedTabs(
                            listOf(stringResource(R.string.projects_photos), stringResource(R.string.projects_videos), stringResource(R.string.projects_links)),
                            mediaTab, { mediaTab = it }
                        )
                    }
                    when (mediaTab) {
                        0 -> {
                            item {
                                TwoButtons(
                                    LiftIcons.Camera, stringResource(R.string.projects_camera), {
                                        newCaptureUri(false)?.let { tempUri = it; cameraLauncher.launch(it) }
                                    },
                                    LiftIcons.Image, stringResource(R.string.projects_gallery), {
                                        galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                                    }
                                )
                            }
                            if (viewModel.addingMedia > 0) item { AddingMediaRow() }
                            mediaGrid(photos, columns = 3, empty = R.string.projects_no_photos) { m ->
                                MediaTile(m, video = false, onOpen = { fullImage = m.url }, onDelete = { viewModel.deleteMedia(m) })
                            }
                        }
                        1 -> {
                            item {
                                TwoButtons(
                                    LiftIcons.Video, stringResource(R.string.projects_record), {
                                        newCaptureUri(true)?.let { tempUri = it; videoLauncher.launch(it) }
                                    },
                                    LiftIcons.Image, stringResource(R.string.projects_gallery), {
                                        galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                                    }
                                )
                            }
                            if (viewModel.addingMedia > 0) item { AddingMediaRow() }
                            mediaGrid(videos, columns = 2, empty = R.string.projects_no_videos) { m ->
                                MediaTile(m, video = true, onOpen = { fullVideo = m.url }, onDelete = { viewModel.deleteMedia(m) })
                            }
                        }
                        else -> {
                            item { PillButton(stringResource(R.string.projects_add_link), { addLink = true }, icon = LiftIcons.Plus, modifier = Modifier.fillMaxWidth()) }
                            if (links.isEmpty()) item { EmptyLine(stringResource(R.string.projects_no_links)) }
                            items(links, key = { it.id }) { m ->
                                LinkRow(m, onOpen = { openUrlSafely(context, if (m.url.startsWith("http")) m.url else "https://${m.url}") }, onDelete = { viewModel.deleteMedia(m) })
                            }
                        }
                    }
                }
                1 -> {
                    item {
                        InputRow(
                            value = newTask, onValueChange = { newTask = it },
                            placeholder = stringResource(R.string.projects_add_task), icon = LiftIcons.Plus,
                            description = stringResource(R.string.projects_add_task)
                        ) {
                            if (newTask.isNotBlank()) { viewModel.addTask(project.id, newTask.trim()); newTask = "" }
                        }
                    }
                    if (checklist.isEmpty()) item { EmptyLine(stringResource(R.string.projects_no_tasks)) }
                    items(checklist, key = { it.id }) { task ->
                        TaskRow(task, onToggle = { viewModel.toggleTask(task) }, onDelete = { viewModel.deleteTask(task) })
                    }
                }
                else -> {
                    item {
                        InputRow(
                            value = newNote, onValueChange = { newNote = it },
                            placeholder = stringResource(R.string.projects_note_hint), icon = LiftIcons.Plus,
                            description = stringResource(R.string.projects_add_note), multiLine = true
                        ) {
                            if (newNote.isNotBlank()) { viewModel.addNote(project.id, newNote); newNote = "" }
                        }
                    }
                    item {
                        PillButton(stringResource(R.string.projects_add_mechanism), { pickMechanism = true }, style = PillStyle.Secondary, icon = LiftIcons.Plus, height = 40.dp)
                    }
                    if (notes.isEmpty()) item { EmptyLine(stringResource(R.string.projects_no_notes)) }
                    items(notes, key = { it.id }) { note ->
                        val mechanismId = mechanismIdOf(note.content)
                        if (mechanismId != null) MechanismNoteCard(mechanismId, onOpen = onOpenMechanism, onDelete = { viewModel.deleteNote(note) })
                        else NoteCard(note, onSave = { viewModel.updateNote(note.copy(content = it)) }, onDelete = { viewModel.deleteNote(note) })
                    }
                }
            }
        }

        fullImage?.let { FullScreenImageViewer(imagePath = it, onDismiss = { fullImage = null }) }
        fullVideo?.let { FullScreenVideoPlayer(videoPath = it, onDismiss = { fullVideo = null }) }

        if (editName) TextEditDialog(
            title = stringResource(R.string.projects_rename), initial = project.name, singleLine = true,
            onDismiss = { editName = false }
        ) { if (it.isNotBlank()) viewModel.updateProject(project.copy(name = it.trim())); editName = false }

        if (editDescription) TextEditDialog(
            title = stringResource(R.string.projects_description_title), initial = project.comment ?: "", singleLine = false,
            onDismiss = { editDescription = false }
        ) { viewModel.updateProject(project.copy(comment = it)); editDescription = false }

        val linkInvalid = stringResource(R.string.projects_link_invalid)
        if (addLink) TextEditDialog(
            title = stringResource(R.string.projects_add_link), initial = "", singleLine = true, placeholder = "https://…",
            confirmText = stringResource(R.string.projects_add), onDismiss = { addLink = false },
            isValid = { it.isBlank() || ProjectExportManager.webLink(it) != null }, errorText = linkInvalid
        ) { url ->
            ProjectExportManager.webLink(url)?.let { viewModel.addMedia(project.id, it, "link") }
            addLink = false
        }


        if (confirmDelete) {
            LiftDialog(title = stringResource(R.string.projects_delete_title), onDismiss = { confirmDelete = false }) {
                Text(stringResource(R.string.projects_delete_text), style = LiftTheme.type.body, color = c.muted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.align(Alignment.End)) {
                    PillButton(stringResource(R.string.common_cancel), { confirmDelete = false }, style = PillStyle.Secondary, height = 40.dp)
                    PillButton(stringResource(R.string.common_remove), {
                        viewModel.deleteProject(project); confirmDelete = false; onBack()
                    }, style = PillStyle.Danger, icon = LiftIcons.Trash, height = 40.dp)
                }
            }
        }

        if (showShare) ShareSheet(project, checklist, notes, media, percent, viewModel) { showShare = false }
        if (pickMechanism) MechanismPickerSheet(onDismiss = { pickMechanism = false }) { id ->
            viewModel.addMechanism(project.id, id)
            pickMechanism = false
        }
    }
}

private val ZipMimeTypes = arrayOf("application/zip", "application/x-zip-compressed", "application/x-zip", "application/octet-stream")

private fun hostOf(url: String): String =
    url.removePrefix("https://").removePrefix("http://").removePrefix("www.").substringBefore('/').ifBlank { url }

@Composable
private fun AddingMediaRow() {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)) {
        CircularProgressIndicator(Modifier.size(18.dp), color = LiftTheme.accent, strokeWidth = 2.dp)
        Text(stringResource(R.string.projects_adding_media), style = LiftTheme.type.caption, color = LiftTheme.colors.muted)
    }
}

private fun ProjectMedia.isLink() = type == "link" ||
    (type != "photo" && type != "video" && (url.startsWith("http") || url.contains("youtube.com") || url.contains("www.")))
private fun ProjectMedia.isVideo() = type == "video" || url.endsWith(".mp4", ignoreCase = true)

@Composable
private fun DangerRoundButton(description: String, onClick: () -> Unit) {
    val c = LiftTheme.colors
    Box(
        Modifier.size(44.dp).clip(CircleShape).background(c.card).border(1.dp, c.rim, CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Icon(LiftIcons.Trash, contentDescription = description, tint = c.error, modifier = Modifier.size(22.dp)) }
}

@Composable
private fun StageSelector(stage: String, onChange: (String) -> Unit) {
    val colour = stageColour(stage)
    var open by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier.height(40.dp).clip(LiftShapes.pill).background(colour.copy(alpha = 0.14f))
                .border(1.dp, colour.copy(alpha = 0.5f), LiftShapes.pill).clickable { open = true }.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(projectStageLabel(stage), style = LiftTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = colour)
            Icon(LiftIcons.Down, contentDescription = stringResource(R.string.projects_change_status), tint = colour, modifier = Modifier.size(18.dp))
        }
        DropdownMenu(
            expanded = open, onDismissRequest = { open = false },
            shape = RoundedCornerShape(20.dp), containerColor = LiftTheme.colors.card
        ) {
            ProjectStages.forEach { s ->
                DropdownMenuItem(
                    text = { Text(projectStageLabel(s), style = LiftTheme.type.body, color = stageColour(s)) },
                    trailingIcon = { if (s == stage) Icon(LiftIcons.Check, null, tint = stageColour(s), modifier = Modifier.size(18.dp)) },
                    onClick = { onChange(s); open = false }
                )
            }
        }
    }
}

@Composable
private fun TwoButtons(icon1: ImageVector, text1: String, on1: () -> Unit, icon2: ImageVector, text2: String, on2: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        PillButton(text1, on1, icon = icon1, style = PillStyle.Secondary, modifier = Modifier.weight(1f))
        PillButton(text2, on2, icon = icon2, style = PillStyle.Secondary, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun EmptyLine(text: String) {
    Text(text, style = LiftTheme.type.caption, color = LiftTheme.colors.muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp))
}

private fun androidx.compose.foundation.lazy.LazyListScope.mediaGrid(
    list: List<ProjectMedia>, columns: Int, empty: Int, tile: @Composable (ProjectMedia) -> Unit
) {
    if (list.isEmpty()) {
        item { EmptyLine(stringResource(empty)) }
        return
    }
    items(list.chunked(columns)) { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { m -> Box(Modifier.weight(1f)) { tile(m) } }
            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun MediaTile(m: ProjectMedia, video: Boolean, onOpen: () -> Unit, onDelete: () -> Unit) {
    val c = LiftTheme.colors
    Box(Modifier.fillMaxWidth().aspectRatio(if (video) 1.4f else 1f).clip(LiftShapes.small).background(c.card2).clickable(onClick = onOpen)) {
        if (video) {
            VideoThumbnail(videoUrl = m.url, modifier = Modifier.fillMaxSize())
            Box(Modifier.align(Alignment.Center).size(44.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.55f)), contentAlignment = Alignment.Center) {
                Icon(LiftIcons.Play, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
            }
        } else {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current).data(m.url).crossfade(true).size(400, 400).build(),
                contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()
            )
        }
        MoreMenu(Modifier.align(Alignment.TopEnd).padding(6.dp), onDelete = onDelete, onDark = true)
    }
}

@Composable
private fun MoreMenu(modifier: Modifier, onDelete: () -> Unit, onEdit: (() -> Unit)? = null, onDark: Boolean = false) {
    val c = LiftTheme.colors
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        Box(
            Modifier.size(32.dp).clip(CircleShape).background(if (onDark) Color.Black.copy(alpha = 0.5f) else Color.Transparent).clickable { open = true },
            contentAlignment = Alignment.Center
        ) { Icon(LiftIcons.More, contentDescription = stringResource(R.string.projects_more), tint = if (onDark) Color.White else c.muted, modifier = Modifier.size(18.dp)) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, shape = RoundedCornerShape(20.dp), containerColor = c.card) {
            if (onEdit != null) DropdownMenuItem(
                text = { Text(stringResource(R.string.projects_edit), style = LiftTheme.type.body, color = c.text) },
                leadingIcon = { Icon(LiftIcons.Pencil, null, tint = c.text, modifier = Modifier.size(18.dp)) },
                onClick = { open = false; onEdit() }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.common_remove), style = LiftTheme.type.body, color = c.error) },
                leadingIcon = { Icon(LiftIcons.Trash, null, tint = c.error, modifier = Modifier.size(18.dp)) },
                onClick = { open = false; onDelete() }
            )
        }
    }
}

@Composable
private fun LinkRow(m: ProjectMedia, onOpen: () -> Unit, onDelete: () -> Unit) {
    val c = LiftTheme.colors
    val host = remember(m.url) { hostOf(m.url) }
    LiftCard(Modifier.fillMaxWidth(), onClick = onOpen, padding = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(40.dp).clip(LiftShapes.small).background(c.card2), contentAlignment = Alignment.Center) {
                Icon(LiftIcons.Link, contentDescription = null, tint = LiftTheme.accentInk, modifier = Modifier.size(20.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(host, style = LiftTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(m.url, style = LiftTheme.type.caption, color = c.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(LiftIcons.Ext, contentDescription = null, tint = c.muted, modifier = Modifier.size(18.dp))
            MoreMenu(Modifier, onDelete = onDelete)
        }
    }
}

@Composable
private fun TaskRow(task: ChecklistItem, onToggle: () -> Unit, onDelete: () -> Unit) {
    val c = LiftTheme.colors
    LiftCard(Modifier.fillMaxWidth(), padding = 0.dp) {
        Row(Modifier.padding(start = 6.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).clip(CircleShape).clickable(onClick = onToggle), contentAlignment = Alignment.Center) {
                if (task.isCompleted) {
                    Box(Modifier.size(22.dp).clip(CircleShape).background(LiftTheme.accent), contentAlignment = Alignment.Center) {
                        Icon(LiftIcons.Check, contentDescription = stringResource(R.string.projects_task_done), tint = c.onAccent, modifier = Modifier.size(14.dp))
                    }
                } else {
                    Box(Modifier.size(22.dp).clip(CircleShape).border(1.5.dp, c.muted, CircleShape))
                }
            }
            Text(
                task.text,
                style = LiftTheme.type.body.copy(textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None),
                color = if (task.isCompleted) c.muted else c.text,
                modifier = Modifier.weight(1f).padding(vertical = 14.dp)
            )
            Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onDelete), contentAlignment = Alignment.Center) {
                Icon(LiftIcons.Trash, contentDescription = stringResource(R.string.common_remove), tint = c.error, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun MechanismNoteCard(mechanismId: String, onOpen: (String) -> Unit, onDelete: () -> Unit) {
    val c = LiftTheme.colors
    val context = LocalContext.current
    val mechanism = remember(mechanismId) { MechanismRepository.index(context)?.mechanisms?.find { it.id == mechanismId } }
    LiftCard(Modifier.fillMaxWidth(), onClick = if (mechanism != null) ({ onOpen(mechanismId) }) else null, padding = 0.dp) {
        Row(
            Modifier.padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(Modifier.size(40.dp).clip(LiftShapes.small).background(LiftTheme.accent.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                Icon(LiftIcons.Mech, contentDescription = null, tint = LiftTheme.accentInk, modifier = Modifier.size(22.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(R.string.projects_mechanism_label).uppercase(), style = LiftTheme.type.label, color = LiftTheme.accentInk)
                Text(mechanism?.title(mechanismLanguage()) ?: stringResource(R.string.projects_mechanism_missing), style = LiftTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = c.text)
            }
            if (mechanism != null) Icon(LiftIcons.Right, contentDescription = null, tint = c.muted, modifier = Modifier.size(18.dp))
            MoreMenu(Modifier, onDelete = onDelete)
        }
    }
}

@Composable
private fun MechanismPickerSheet(onDismiss: () -> Unit, onPick: (String) -> Unit) {
    val context = LocalContext.current
    val index = remember { MechanismRepository.index(context) }
    val categories = index?.categories.orEmpty()
    val mechanisms = index?.mechanisms.orEmpty()
    val lang = mechanismLanguage()
    LiftSheet(stringResource(R.string.projects_pick_mechanism), onDismiss) {
        LazyColumn(Modifier.heightIn(max = 480.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            categories.forEach { cat ->
                val list = mechanisms.filter { it.categoryId == cat.id }
                if (list.isNotEmpty()) {
                    item(key = "cat_${cat.id}") { SectionLabel(cat.title(lang), Modifier.padding(top = 6.dp)) }
                    items(list, key = { it.id }) { m -> SheetRow(LiftIcons.Mech, m.title(lang)) { onPick(m.id) } }
                }
            }
        }
    }
}

@Composable
private fun NoteCard(note: ProjectNote, onSave: (String) -> Unit, onDelete: () -> Unit) {
    val c = LiftTheme.colors
    var editing by remember { mutableStateOf(false) }
    var text by remember(note.id) { mutableStateOf(note.content) }
    LiftCard(Modifier.fillMaxWidth(), padding = 0.dp) {
        if (editing) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BasicTextField(
                    value = text, onValueChange = { text = it },
                    textStyle = LiftTheme.type.body.copy(color = c.text), cursorBrush = SolidColor(LiftTheme.accent),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp).clip(LiftShapes.small).background(c.card2).padding(12.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.align(Alignment.End)) {
                    PillButton(stringResource(R.string.common_cancel), { text = note.content; editing = false }, style = PillStyle.Secondary, height = 40.dp)
                    PillButton(stringResource(R.string.projects_save), { onSave(text); editing = false }, height = 40.dp)
                }
            }
        } else {
            Row(Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 6.dp), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f).padding(top = 6.dp, bottom = 6.dp)) { MarkdownContent(content = note.content) }
                MoreMenu(Modifier.padding(top = 2.dp), onDelete = onDelete, onEdit = { text = note.content; editing = true })
            }
        }
    }
}

@Composable
private fun InputRow(
    value: String, onValueChange: (String) -> Unit, placeholder: String, icon: ImageVector, description: String,
    multiLine: Boolean = false, onSubmit: () -> Unit
) {
    val c = LiftTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        BasicTextField(
            value = value, onValueChange = onValueChange,
            singleLine = !multiLine, maxLines = if (multiLine) 6 else 1,
            textStyle = LiftTheme.type.body.copy(color = c.text), cursorBrush = SolidColor(LiftTheme.accent),
            keyboardOptions = KeyboardOptions(imeAction = if (multiLine) ImeAction.Default else ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onSubmit() }),
            modifier = Modifier.weight(1f),
            decorationBox = { inner ->
                Box(
                    Modifier.heightIn(min = 52.dp).clip(RoundedCornerShape(26.dp)).background(c.card)
                        .border(1.dp, if (multiLine) LiftTheme.accent.copy(alpha = 0.6f) else c.rim, RoundedCornerShape(26.dp))
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (value.isEmpty()) Text(placeholder, style = LiftTheme.type.body, color = c.muted)
                    inner()
                }
            }
        )
        RoundIconButton(icon, description, onClick = onSubmit, filled = true, size = 52.dp)
    }
}

@Composable
private fun TextEditDialog(
    title: String, initial: String, singleLine: Boolean, onDismiss: () -> Unit,
    placeholder: String = "", confirmText: String? = null,
    isValid: (String) -> Boolean = { true }, errorText: String = "", onConfirm: (String) -> Unit
) {
    val c = LiftTheme.colors
    var text by remember { mutableStateOf(initial) }
    var showError by remember { mutableStateOf(false) }
    LiftDialog(title = title, onDismiss = onDismiss) {
        BasicTextField(
            value = text, onValueChange = { text = it; showError = false }, singleLine = singleLine, maxLines = if (singleLine) 1 else 8,
            textStyle = LiftTheme.type.body.copy(color = c.text), cursorBrush = SolidColor(LiftTheme.accent),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                Box(
                    Modifier.fillMaxWidth().heightIn(min = if (singleLine) 48.dp else 110.dp).clip(RoundedCornerShape(20.dp))
                        .background(c.card2).padding(horizontal = 16.dp, vertical = 14.dp),
                    contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart
                ) {
                    if (text.isEmpty()) Text(placeholder, style = LiftTheme.type.body, color = c.muted)
                    inner()
                }
            }
        )
        if (showError) Text(errorText, style = LiftTheme.type.caption, color = c.error)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.align(Alignment.End)) {
            PillButton(stringResource(R.string.common_cancel), onDismiss, style = PillStyle.Secondary, height = 40.dp)
            PillButton(confirmText ?: stringResource(R.string.projects_save), { if (isValid(text)) onConfirm(text) else showError = true }, height = 40.dp)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShareSheet(
    project: Project, checklist: List<ChecklistItem>, notes: List<ProjectNote>, media: List<ProjectMedia>,
    percent: Int, viewModel: ProjectViewModel, onDismiss: () -> Unit
) {
    val c = LiftTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    val colors = LiftTheme.colors
    fun saveImage() {
        scope.launch {
            busy = true
            try {
                if (ProjectCaptureUtils.captureAndSave(context, project, checklist, notes, media, percent, colors)) {
                    com.draxilmotion.liftarm.ui.design.LiftNotice.show(context.getString(R.string.projects_saved), com.draxilmotion.liftarm.ui.design.LiftNotice.Kind.SUCCESS)
                } else {
                    com.draxilmotion.liftarm.ui.design.LiftNotice.show(context.getString(R.string.projects_save_failed), com.draxilmotion.liftarm.ui.design.LiftNotice.Kind.ERROR)
                }
            } catch (e: Exception) {
                com.draxilmotion.liftarm.ui.design.LiftNotice.show(context.getString(R.string.projects_share_error, e.message ?: ""), com.draxilmotion.liftarm.ui.design.LiftNotice.Kind.ERROR)
            } finally { busy = false; onDismiss() }
        }
    }
    val storagePermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) saveImage()
        else com.draxilmotion.liftarm.ui.design.LiftNotice.show(context.getString(R.string.projects_storage_permission), com.draxilmotion.liftarm.ui.design.LiftNotice.Kind.WARNING)
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) {
            busy = true
            viewModel.exportProject(uri, project, checklist, notes, media) { busy = false; onDismiss() }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = c.card,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { Box(Modifier.padding(top = 10.dp, bottom = 6.dp).size(width = 36.dp, height = 4.dp).clip(CircleShape).background(c.muted.copy(alpha = 0.5f))) }
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.projects_share_title), style = LiftTheme.type.screenTitle, color = c.text, modifier = Modifier.weight(1f))
                if (busy) CircularProgressIndicator(Modifier.size(22.dp), color = LiftTheme.accent)
            }
            ShareOption(LiftIcons.Zip, stringResource(R.string.projects_share_zip), stringResource(R.string.projects_share_zip_sub), !busy) {
                exportLauncher.launch("${project.name.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim().ifBlank { "project" }}.zip")
            }
            ShareOption(LiftIcons.Image, stringResource(R.string.projects_share_image), stringResource(R.string.projects_share_image_sub), !busy) {
                scope.launch {
                    busy = true
                    try {
                        val uris = ProjectCaptureUtils.captureAndShare(context, project, checklist, notes, media, percent, colors)
                        if (uris.isNotEmpty()) {
                            val intent = if (uris.size == 1) {
                                android.content.Intent(android.content.Intent.ACTION_SEND).putExtra(android.content.Intent.EXTRA_STREAM, uris[0])
                            } else {
                                android.content.Intent(android.content.Intent.ACTION_SEND_MULTIPLE).putParcelableArrayListExtra(android.content.Intent.EXTRA_STREAM, ArrayList(uris))
                            }
                            intent.type = "image/png"
                            intent.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            context.startActivity(android.content.Intent.createChooser(intent, context.getString(R.string.projects_share_image)))
                        }
                    } catch (e: Exception) {
                        com.draxilmotion.liftarm.ui.design.LiftNotice.show(context.getString(R.string.projects_share_error, e.message ?: ""), com.draxilmotion.liftarm.ui.design.LiftNotice.Kind.ERROR)
                    } finally { busy = false; onDismiss() }
                }
            }
            ShareOption(LiftIcons.Download, stringResource(R.string.projects_save_image), stringResource(R.string.projects_save_image_sub), !busy) {
                val needsPermission = android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.Q &&
                    androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.WRITE_EXTERNAL_STORAGE) != android.content.pm.PackageManager.PERMISSION_GRANTED
                if (needsPermission) storagePermission.launch(android.Manifest.permission.WRITE_EXTERNAL_STORAGE) else saveImage()
            }
        }
    }
}

@Composable
private fun ShareOption(icon: ImageVector, title: String, subtitle: String, enabled: Boolean, onClick: () -> Unit) {
    val c = LiftTheme.colors
    Row(
        Modifier.fillMaxWidth().clip(LiftShapes.card).background(c.card2).clickable(enabled = enabled, onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(Modifier.size(48.dp).clip(LiftShapes.small).background(LiftTheme.accent.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = LiftTheme.accentInk, modifier = Modifier.size(24.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = LiftTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = c.text)
            Text(subtitle, style = LiftTheme.type.caption, color = c.muted)
        }
        Icon(LiftIcons.Right, contentDescription = null, tint = c.muted, modifier = Modifier.size(20.dp))
    }
}
