package com.draxilmotion.liftarm.ui

import android.app.Activity
import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.draxilmotion.liftarm.R
import com.draxilmotion.liftarm.ui.RcProfile
import com.draxilmotion.liftarm.ui.RcTag
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import com.draxilmotion.liftarm.ui.design.LiftIcons
import com.draxilmotion.liftarm.ui.design.LiftDialog
import com.draxilmotion.liftarm.ui.design.PillButton
import com.draxilmotion.liftarm.ui.design.PillStyle
import com.draxilmotion.liftarm.ui.design.RoundIconButton
import com.draxilmotion.liftarm.ui.design.SideNavPill
import com.draxilmotion.liftarm.ui.theme.LiftSection
import com.draxilmotion.liftarm.ui.theme.LiftShapes
import com.draxilmotion.liftarm.ui.theme.LiftTheme
import com.draxilmotion.liftarm.ui.theme.LocalLiftSection
import kotlinx.coroutines.launch

@Composable
fun RcMocScreen(
    onLaunchController: (RcProfile) -> Unit,
    onBack: () -> Unit = {},
    onSelectSection: (Int) -> Unit,
    viewModel: RcMocViewModel = viewModel()
) {
    val profiles by viewModel.profiles.collectAsState()
    val context = LocalContext.current
    val activity = context as? Activity
    val window = activity?.window

    DisposableEffect(Unit) {
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_USER_LANDSCAPE
        if (window != null) {
            val insetsController = WindowCompat.getInsetsController(window, window.decorView)
            insetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            insetsController.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
        }
    }

    fun restorePortrait() {
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        if (window != null) {
            val insetsController = WindowCompat.getInsetsController(window, window.decorView)
            insetsController.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    BackHandler {
        restorePortrait()
        onBack()
    }

    var selectedProfileId by remember { mutableLongStateOf(-1L) }

    LaunchedEffect(profiles) {
        if (selectedProfileId == -1L && profiles.isNotEmpty()) {
            selectedProfileId = profiles.first().id
        }
    }

    val selectedProfile = profiles.find { it.id == selectedProfileId }
    val historicalTags = profiles.flatMap { it.tags }.distinctBy { it.text }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let {
            selectedProfile?.let { profile ->
                viewModel.exportProfile(context, profile, it)
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            viewModel.importProfile(context, it)
        }
    }

    var showAddDialog by remember { mutableStateOf(false) }
    var profileToEdit by remember { mutableStateOf<RcProfile?>(null) }
    var profileToDelete by remember { mutableStateOf<RcProfile?>(null) }
    val navItems = listOf(
        com.draxilmotion.liftarm.ui.design.NavItem(stringResource(R.string.nav_home), LiftIcons.Home, LiftSection.Home),
        com.draxilmotion.liftarm.ui.design.NavItem(stringResource(R.string.nav_collection), LiftIcons.Collection, LiftSection.Collection),
        com.draxilmotion.liftarm.ui.design.NavItem(stringResource(R.string.nav_tools), LiftIcons.Tools, LiftSection.Tools),
        com.draxilmotion.liftarm.ui.design.NavItem(stringResource(R.string.nav_projects), LiftIcons.Projects, LiftSection.Projects),
        com.draxilmotion.liftarm.ui.design.NavItem(stringResource(R.string.nav_rc), LiftIcons.Rc, LiftSection.Rc)
    )

    CompositionLocalProvider(LocalLiftSection provides LiftSection.Rc) {
        val c = LiftTheme.colors
        Row(
            Modifier.fillMaxSize().background(c.bg).padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SideNavPill(
                items = navItems,
                selectedIndex = 4,
                onSelect = { i -> if (i != 4) { restorePortrait(); onSelectSection(i) } }
            )

            Column(Modifier.weight(1f).fillMaxHeight()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.rc_title), style = LiftTheme.type.screenTitle, color = c.text, modifier = Modifier.weight(1f))
                    RoundIconButton(LiftIcons.Upload, stringResource(R.string.rc_import), onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) })
                    RoundIconButton(LiftIcons.Plus, stringResource(R.string.rc_new_profile), onClick = { showAddDialog = true }, filled = true)
                }
                Spacer(Modifier.height(12.dp))
                if (profiles.isEmpty()) {
                    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Icon(LiftIcons.Rc, null, tint = LiftTheme.accentInk, modifier = Modifier.size(40.dp))
                        Text(stringResource(R.string.rc_empty), style = LiftTheme.type.heading, color = c.text, modifier = Modifier.padding(top = 8.dp))
                        Text(stringResource(R.string.rc_empty_sub), style = LiftTheme.type.caption, color = c.muted)
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 12.dp)) {
                        items(profiles, key = { it.id }) { profile ->
                            ProfileItem(
                                profile = profile,
                                isSelected = selectedProfileId == profile.id,
                                onClick = { selectedProfileId = profile.id },
                                onEdit = { profileToEdit = it },
                                onDelete = { profileToDelete = profile },
                                onTogglePin = { viewModel.togglePin(profile) },
                                onExport = {
                                    selectedProfileId = profile.id
                                    exportLauncher.launch("${profile.name}.json")
                                }
                            )
                        }
                    }
                }
            }

            Box(
                Modifier.weight(1.15f).fillMaxHeight().clip(LiftShapes.card).background(c.card)
                    .border(1.dp, c.rim, LiftShapes.card).padding(18.dp)
            ) {
                if (selectedProfile != null) {
                    ProfileDetailView(
                        profile = selectedProfile,
                        onLaunch = { onLaunchController(selectedProfile) },
                        onEdit = { profileToEdit = selectedProfile },
                        onTogglePin = { viewModel.togglePin(selectedProfile) },
                        onExport = { exportLauncher.launch("${selectedProfile.name}.json") },
                        onDelete = { viewModel.deleteProfile(selectedProfile) }
                    )
                } else {
                    Text(stringResource(R.string.rc_select_profile), style = LiftTheme.type.body, color = c.muted, modifier = Modifier.align(Alignment.Center))
                }
            }
        }

        if (showAddDialog) {
            ProfileEditDialog(
                title = stringResource(R.string.rc_new_profile),
                historicalTags = historicalTags,
                onDismiss = { showAddDialog = false },
                onConfirm = { name, comment, image, tags ->
                    viewModel.addProfile(name, comment, image, tags)
                    showAddDialog = false
                }
            )
        }
        profileToEdit?.let { profile ->
            ProfileEditDialog(
                title = stringResource(R.string.rc_edit_profile),
                profile = profile,
                historicalTags = historicalTags,
                onDismiss = { profileToEdit = null },
                onConfirm = { name, comment, image, tags ->
                    viewModel.updateProfile(profile, name, comment, image, tags)
                    profileToEdit = null
                }
            )
        }
        profileToDelete?.let { profile ->
            LiftDialog(title = stringResource(R.string.rc_delete_title), onDismiss = { profileToDelete = null }) {
                Text(stringResource(R.string.rc_delete_text, profile.name), style = LiftTheme.type.body, color = LiftTheme.colors.muted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.align(Alignment.End)) {
                    PillButton(stringResource(R.string.common_cancel), { profileToDelete = null }, style = PillStyle.Secondary, height = 40.dp)
                    PillButton(stringResource(R.string.common_remove), {
                        if (selectedProfileId == profile.id) selectedProfileId = -1L
                        viewModel.deleteProfile(profile)
                        profileToDelete = null
                    }, style = PillStyle.Danger, icon = LiftIcons.Trash, height = 40.dp)
                }
            }
        }
    }
}

@Composable
private fun ProfilePicture(url: String?, modifier: Modifier, iconSize: Int = 24) {
    Box(modifier.clip(LiftShapes.small).background(LiftTheme.colors.card2), contentAlignment = Alignment.Center) {
        if (url != null) AsyncImage(model = url, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Icon(LiftIcons.Rc, null, tint = LiftTheme.colors.muted, modifier = Modifier.size(iconSize.dp))
    }
}

@Composable
private fun TagPill(tag: RcTag, onClick: (() -> Unit)? = null, removable: Boolean = false, faded: Boolean = false) {
    val col = Color(tag.color)
    Row(
        Modifier.clip(LiftShapes.pill).background(col.copy(alpha = if (faded) 0.08f else 0.16f))
            .border(1.dp, col.copy(alpha = if (faded) 0.25f else 0.45f), LiftShapes.pill)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text("#${tag.text}", style = LiftTheme.type.caption.copy(fontWeight = FontWeight.SemiBold), color = col.copy(alpha = if (faded) 0.7f else 1f), maxLines = 1)
        if (removable) Icon(LiftIcons.X, null, tint = col, modifier = Modifier.size(12.dp))
    }
}

@Composable
private fun ProfileMenu(profile: RcProfile, onTogglePin: () -> Unit, onEdit: () -> Unit, onExport: () -> Unit, onDelete: () -> Unit, size: Int = 36) {
    val c = LiftTheme.colors
    var open by remember { mutableStateOf(false) }
    Box {
        Box(Modifier.size(size.dp).clip(CircleShape).clickable { open = true }, contentAlignment = Alignment.Center) {
            Icon(LiftIcons.More, stringResource(R.string.projects_more), tint = c.muted, modifier = Modifier.size(20.dp))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, shape = RoundedCornerShape(20.dp), containerColor = c.card) {
            DropdownMenuItem(text = { Text(stringResource(if (profile.isPinned) R.string.rc_unpin else R.string.rc_pin), style = LiftTheme.type.body, color = c.text) },
                leadingIcon = { Icon(LiftIcons.Pin, null, tint = c.text, modifier = Modifier.size(18.dp)) }, onClick = { open = false; onTogglePin() })
            DropdownMenuItem(text = { Text(stringResource(R.string.projects_edit), style = LiftTheme.type.body, color = c.text) },
                leadingIcon = { Icon(LiftIcons.Pencil, null, tint = c.text, modifier = Modifier.size(18.dp)) }, onClick = { open = false; onEdit() })
            DropdownMenuItem(text = { Text(stringResource(R.string.rc_export), style = LiftTheme.type.body, color = c.text) },
                leadingIcon = { Icon(LiftIcons.Download, null, tint = c.text, modifier = Modifier.size(18.dp)) }, onClick = { open = false; onExport() })
            DropdownMenuItem(text = { Text(stringResource(R.string.common_remove), style = LiftTheme.type.body, color = c.error) },
                leadingIcon = { Icon(LiftIcons.Trash, null, tint = c.error, modifier = Modifier.size(18.dp)) }, onClick = { open = false; onDelete() })
        }
    }
}

@Composable
fun ProfileItem(
    profile: RcProfile,
    isSelected: Boolean,
    onClick: () -> Unit,
    onEdit: (RcProfile) -> Unit,
    onDelete: (RcProfile) -> Unit,
    onTogglePin: (RcProfile) -> Unit,
    onExport: () -> Unit
) {
    val c = LiftTheme.colors
    Row(
        Modifier.fillMaxWidth().clip(LiftShapes.card)
            .background(if (isSelected) LiftTheme.accent.copy(alpha = 0.10f) else c.card)
            .border(1.dp, if (isSelected) LiftTheme.accent.copy(alpha = 0.7f) else c.rim, LiftShapes.card)
            .clickable(onClick = onClick).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ProfilePicture(profile.previewImage, Modifier.size(56.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (profile.isPinned) Icon(LiftIcons.Pin, stringResource(R.string.rc_pinned), tint = LiftTheme.accentInk, modifier = Modifier.size(14.dp))
                Text(profile.name, style = LiftTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = c.text, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            }
            if (!profile.comment.isNullOrBlank()) Text(profile.comment, style = LiftTheme.type.caption, color = c.muted, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            if (profile.tags.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 2.dp)) {
                profile.tags.take(3).forEach { TagPill(it) }
            }
        }
        ProfileMenu(profile, { onTogglePin(profile) }, { onEdit(profile) }, onExport, { onDelete(profile) })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileDetailView(
    profile: RcProfile,
    onLaunch: () -> Unit,
    onEdit: () -> Unit = {},
    onTogglePin: () -> Unit = {},
    onExport: () -> Unit = {},
    onDelete: () -> Unit = {}
) {
    val c = LiftTheme.colors
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(profile.name, style = LiftTheme.type.screenTitle, color = c.text, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            PillButton(stringResource(R.string.rc_launch), onLaunch, icon = LiftIcons.Play)
        }
        if (!profile.comment.isNullOrBlank()) Text(profile.comment, style = LiftTheme.type.body, color = c.muted)
        if (profile.tags.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            profile.tags.forEach { TagPill(it) }
        }
        Box(Modifier.fillMaxWidth().weight(1f).clip(LiftShapes.card).background(c.card2), contentAlignment = Alignment.Center) {
            if (profile.previewImage != null) {
                AsyncImage(model = profile.previewImage, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(LiftIcons.Image, null, tint = c.muted, modifier = Modifier.size(40.dp))
                    Text(stringResource(R.string.rc_no_picture), style = LiftTheme.type.caption, color = c.muted)
                }
            }
        }
    }
}

private val TagColours = listOf(0xFF4DA3FF, 0xFFFF6B6B, 0xFF3DDC97, 0xFFF5C400, 0xFFA78BFA)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileEditDialog(
    title: String,
    profile: RcProfile? = null,
    historicalTags: List<RcTag> = emptyList(),
    onDismiss: () -> Unit,
    onConfirm: (String, String, String?, List<RcTag>) -> Unit
) {
    CompositionLocalProvider(LocalLiftSection provides LiftSection.Rc) {
        val c = LiftTheme.colors
        var name by remember { mutableStateOf(profile?.name ?: "") }
        var comment by remember { mutableStateOf(profile?.comment ?: "") }
        var imageUri by remember { mutableStateOf(profile?.previewImage) }
        val tags = remember { mutableStateListOf<RcTag>().apply { profile?.let { addAll(it.tags) } } }
        var newTag by remember { mutableStateOf("") }
        var colour by remember { mutableLongStateOf(TagColours.first()) }
        val pickContext = LocalContext.current

        val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            uri?.let { picked -> com.draxilmotion.liftarm.util.StorageUtils.copyUriToInternalStorage(pickContext, picked, "rc_previews")?.let { imageUri = it } }
        }

        androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Column(
                Modifier.widthIn(max = 620.dp).fillMaxWidth(0.9f).clip(RoundedCornerShape(28.dp)).background(c.card)
                    .border(1.dp, c.rim, RoundedCornerShape(28.dp)).verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(title, style = LiftTheme.type.heading, color = c.text, modifier = Modifier.weight(1f))
                    RoundIconButton(LiftIcons.X, stringResource(R.string.online_close), onClick = onDismiss, size = 36.dp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(
                        Modifier.size(104.dp).clip(LiftShapes.card).background(c.card2)
                            .border(1.5.dp, c.muted.copy(alpha = 0.5f), LiftShapes.card).clickable { imagePicker.launch("image/*") },
                        contentAlignment = Alignment.Center
                    ) {
                        if (imageUri != null) AsyncImage(model = imageUri, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        else Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(LiftIcons.Image, null, tint = c.muted, modifier = Modifier.size(24.dp))
                            Text(stringResource(R.string.rc_add_photo), style = LiftTheme.type.caption, color = c.muted)
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DialogField(name, { name = it }, stringResource(R.string.rc_profile_name), singleLine = true)
                        DialogField(comment, { comment = it }, stringResource(R.string.rc_profile_description), singleLine = false)
                    }
                }
                Column(
                    Modifier.fillMaxWidth().clip(LiftShapes.card).background(c.card2).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        com.draxilmotion.liftarm.ui.design.SectionLabel(stringResource(R.string.rc_tags), Modifier.weight(1f))
                        Text(stringResource(R.string.rc_tags_hint), style = LiftTheme.type.caption, color = c.muted)
                    }
                    val others = historicalTags.filter { h -> tags.none { it.text == h.text } }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        tags.toList().forEach { t -> TagPill(t, onClick = { tags.remove(t) }, removable = true) }
                        others.forEach { t -> TagPill(t, onClick = { tags.add(t) }, faded = true) }
                        if (tags.isEmpty() && others.isEmpty()) Text(stringResource(R.string.rc_no_tags), style = LiftTheme.type.caption, color = c.muted)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.weight(1f)) { DialogField(newTag, { newTag = it }, stringResource(R.string.rc_new_tag), singleLine = true) }
                        TagColours.forEach { col ->
                            Box(
                                Modifier.size(28.dp).clip(CircleShape).background(Color(col))
                                    .then(if (colour == col) Modifier.border(2.5.dp, c.text, CircleShape) else Modifier)
                                    .clickable { colour = col }
                            )
                        }
                        RoundIconButton(LiftIcons.Plus, stringResource(R.string.rc_add_tag), onClick = {
                            val t = newTag.trim()
                            if (t.isNotEmpty() && tags.none { it.text == t }) { tags.add(RcTag(t, colour)); newTag = "" }
                        }, filled = true, size = 40.dp)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.align(Alignment.End)) {
                    PillButton(stringResource(R.string.common_cancel), onDismiss, style = PillStyle.Secondary, height = 44.dp)
                    PillButton(stringResource(R.string.projects_save), {
                        val typed = newTag.trim()
                        if (typed.isNotEmpty() && tags.none { it.text == typed }) tags.add(RcTag(typed, colour))
                        onConfirm(name, comment, imageUri, tags.toList())
                    }, enabled = name.isNotBlank(), height = 44.dp)
                }
            }
        }
    }
}

@Composable
private fun DialogField(value: String, onChange: (String) -> Unit, placeholder: String, singleLine: Boolean) {
    val c = LiftTheme.colors
    BasicTextField(
        value = value, onValueChange = onChange, singleLine = singleLine, maxLines = if (singleLine) 1 else 3,
        textStyle = LiftTheme.type.body.copy(color = c.text), cursorBrush = SolidColor(LiftTheme.accent),
        modifier = Modifier.fillMaxWidth(),
        decorationBox = { inner ->
            Box(
                Modifier.fillMaxWidth().heightIn(min = if (singleLine) 46.dp else 64.dp).clip(RoundedCornerShape(23.dp)).background(c.bg)
                    .border(1.dp, c.rim, RoundedCornerShape(23.dp)).padding(horizontal = 16.dp, vertical = 12.dp),
                contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart
            ) {
                if (value.isEmpty()) Text(placeholder, style = LiftTheme.type.body, color = c.muted)
                inner()
            }
        }
    )
}
