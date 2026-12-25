package com.draxilmotion.liftarm.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.draxilmotion.liftarm.R
import com.draxilmotion.liftarm.data.LegoSet
import com.draxilmotion.liftarm.data.PartUsage
import com.draxilmotion.liftarm.data.UserPart
import com.draxilmotion.liftarm.ui.design.LiftCard
import com.draxilmotion.liftarm.ui.design.LiftDialog
import com.draxilmotion.liftarm.ui.design.LiftIcons
import com.draxilmotion.liftarm.ui.design.LiftMotion
import com.draxilmotion.liftarm.ui.design.LiftSearchField
import com.draxilmotion.liftarm.ui.design.ListDivider
import com.draxilmotion.liftarm.ui.design.ListGroup
import com.draxilmotion.liftarm.ui.design.ListRow
import com.draxilmotion.liftarm.ui.design.LocalBottomBarSpace
import com.draxilmotion.liftarm.ui.design.PillButton
import com.draxilmotion.liftarm.ui.design.PillStyle
import com.draxilmotion.liftarm.ui.design.RoundIconButton
import com.draxilmotion.liftarm.ui.design.SegmentedTabs
import com.draxilmotion.liftarm.ui.design.StepperPill
import com.draxilmotion.liftarm.ui.theme.LiftSection
import com.draxilmotion.liftarm.ui.theme.LiftShapes
import com.draxilmotion.liftarm.ui.theme.LiftTheme
import com.draxilmotion.liftarm.ui.theme.LocalLiftSection

@Composable
fun CollectionScreen(
    viewModel: RebrickableViewModel,
    projectViewModel: ProjectViewModel,
    setsListState: LazyListState = rememberLazyListState(),
    partsListState: LazyListState = rememberLazyListState(),
    onImportClick: () -> Unit,
    onExportClick: () -> Unit,
    onOpenSearch: () -> Unit
) {
    CompositionLocalProvider(LocalLiftSection provides LiftSection.Collection) {
        val c = LiftTheme.colors
        var tab by rememberSaveable { mutableIntStateOf(0) }
        var query by rememberSaveable { mutableStateOf("") }
        var showFileMenu by remember { mutableStateOf(false) }
        var showPaste by remember { mutableStateOf(false) }
        val userParts by projectViewModel.userParts.collectAsState()
        val setCopies by viewModel.ownedSetQuantities.collectAsState()

        LaunchedEffect(tab, userParts, setCopies) {
            if (tab == 2) viewModel.calculateAllParts(userParts)
        }

        Column(Modifier.fillMaxSize().background(c.bg).statusBarsPadding()) {
            Column(
                Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.collection_title), style = LiftTheme.type.title, color = c.text, modifier = Modifier.weight(1f))
                    RoundIconButton(LiftIcons.Upload, stringResource(R.string.collection_files), onClick = { showFileMenu = true })
                }
                if (viewModel.imagesLeft > 0) {
                    Text(stringResource(R.string.collection_images_left, viewModel.imagesLeft), style = LiftTheme.type.caption, color = c.muted)
                }
                LiftSearchField(query, { query = it }, stringResource(R.string.collection_search_hint))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SegmentedTabs(
                        items = listOf(stringResource(R.string.tab_sets), stringResource(R.string.tab_parts), stringResource(R.string.collection_tab_all)),
                        selectedIndex = tab,
                        onSelect = { tab = it },
                        modifier = Modifier.weight(1f)
                    )
                    RoundIconButton(LiftIcons.Globe, stringResource(R.string.collection_find_online), onClick = onOpenSearch, size = 48.dp)
                }
            }
            Spacer(Modifier.height(16.dp))
            Crossfade(targetState = tab, animationSpec = tween(LiftMotion.FAST), label = "collectionTab", modifier = Modifier.weight(1f)) { t ->
                when (t) {
                    0 -> SetsTab(viewModel, query.trim(), setsListState, onOpenSearch)
                    1 -> PartsTab(projectViewModel, userParts, query.trim(), partsListState, onOpenSearch)
                    else -> AllPartsTab(viewModel, query.trim(), onOpenSearch)
                }
            }
        }

        if (showFileMenu) {
            LiftDialog(title = stringResource(R.string.collection_files), onDismiss = { showFileMenu = false }) {
                ListGroup {
                    ListRow(
                        stringResource(R.string.collection_import),
                        subtitle = stringResource(R.string.collection_import_sub),
                        icon = LiftIcons.Upload,
                        onClick = { showFileMenu = false; onImportClick() }
                    )
                    ListDivider()
                    ListRow(
                        stringResource(R.string.collection_paste),
                        subtitle = stringResource(R.string.collection_paste_sub),
                        icon = LiftIcons.Doc,
                        onClick = { showFileMenu = false; showPaste = true }
                    )
                    ListDivider()
                    ListRow(
                        stringResource(R.string.collection_export),
                        subtitle = stringResource(R.string.collection_export_sub),
                        icon = LiftIcons.Share,
                        onClick = { showFileMenu = false; onExportClick() }
                    )
                }
            }
        }

        if (showPaste) PasteListDialog(onDismiss = { showPaste = false }, onImport = { text ->
            val ok = viewModel.importText(text)
            if (ok) showPaste = false
            ok
        })
    }
}

@Composable
private fun PasteListDialog(onDismiss: () -> Unit, onImport: (String) -> Boolean) {
    val c = LiftTheme.colors
    var text by remember { mutableStateOf("") }
    var failed by remember { mutableStateOf(false) }
    LiftDialog(title = stringResource(R.string.collection_paste), onDismiss = onDismiss) {
        Text(stringResource(R.string.collection_paste_hint), style = LiftTheme.type.caption, color = c.muted)
        androidx.compose.foundation.text.BasicTextField(
            value = text, onValueChange = { text = it; failed = false },
            textStyle = LiftTheme.type.caption.copy(color = c.text, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace),
            cursorBrush = androidx.compose.ui.graphics.SolidColor(LiftTheme.accent),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                Box(
                    Modifier.fillMaxWidth().height(180.dp).clip(LiftShapes.card).background(c.bg)
                        .border(1.dp, if (failed) Color(0xFFFF453A) else c.rim, LiftShapes.card).padding(12.dp)
                ) { inner() }
            }
        )
        if (failed) Text(stringResource(R.string.collection_paste_failed), style = LiftTheme.type.caption, color = Color(0xFFFF453A))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.align(Alignment.End)) {
            PillButton(stringResource(R.string.common_cancel), onDismiss, style = PillStyle.Secondary, height = 40.dp)
            PillButton(stringResource(R.string.collection_paste_import), { if (!onImport(text)) failed = true }, height = 40.dp)
        }
    }
}

@Composable
fun ImportConfirmDialog(parsed: com.draxilmotion.liftarm.util.ParsedCollection, onCancel: () -> Unit, onConfirm: (replace: Boolean) -> Unit) {
    CompositionLocalProvider(LocalLiftSection provides LiftSection.Collection) {
        val c = LiftTheme.colors
        val sets = parsed.items.filterIsInstance<com.draxilmotion.liftarm.util.ImportedItem.Set>().sumOf { it.quantity }
        val parts = parsed.items.filterIsInstance<com.draxilmotion.liftarm.util.ImportedItem.Part>().sumOf { it.quantity }
        LiftDialog(title = stringResource(R.string.collection_import_found_title), onDismiss = onCancel) {
            Text(stringResource(R.string.collection_import_found, parsed.format, sets, parts), style = LiftTheme.type.body, color = c.text)
            Text(stringResource(R.string.collection_import_mode_hint), style = LiftTheme.type.caption, color = c.muted)
            PillButton(stringResource(R.string.collection_import_add), { onConfirm(false) }, modifier = Modifier.fillMaxWidth(), height = 44.dp)
            PillButton(stringResource(R.string.collection_import_replace), { onConfirm(true) }, style = PillStyle.Danger, modifier = Modifier.fillMaxWidth(), height = 44.dp)
            PillButton(stringResource(R.string.common_cancel), onCancel, style = PillStyle.Secondary, modifier = Modifier.fillMaxWidth(), height = 44.dp)
        }
    }
}

@Composable
fun ImportReportDialog(report: ImportReport, onDismiss: () -> Unit) {
    CompositionLocalProvider(LocalLiftSection provides LiftSection.Collection) {
        val c = LiftTheme.colors
        LiftDialog(title = stringResource(R.string.collection_import_done_title), onDismiss = onDismiss) {
            Text(stringResource(R.string.collection_import_done, report.sets, report.parts, report.lots), style = LiftTheme.type.body, color = c.text)
            if (report.missing.isNotEmpty()) {
                Text(stringResource(R.string.collection_import_missing, report.missing.size), style = LiftTheme.type.caption, color = Color(0xFFFFA000))
                Text(report.missing.take(30).joinToString(", "), style = LiftTheme.type.caption, color = c.muted)
            }
            PillButton(stringResource(R.string.common_ok), onDismiss, height = 40.dp, modifier = Modifier.align(Alignment.End))
        }
    }
}

@Composable
fun ImportErrorDialog(message: String, onDismiss: () -> Unit) {
    CompositionLocalProvider(LocalLiftSection provides LiftSection.Collection) {
        LiftDialog(title = stringResource(R.string.collection_import_failed_title), onDismiss = onDismiss) {
            Text(message, style = LiftTheme.type.body, color = LiftTheme.colors.muted)
            PillButton(stringResource(R.string.common_ok), onDismiss, height = 40.dp, modifier = Modifier.align(Alignment.End))
        }
    }
}

@Composable
private fun SetsTab(viewModel: RebrickableViewModel, query: String, listState: LazyListState, onOpenSearch: () -> Unit) {
    val ownedSets by viewModel.ownedSets.collectAsState()
    val totalSets by viewModel.totalSetsCount.collectAsState()
    val copies by viewModel.ownedSetQuantities.collectAsState()
    var setToRemove by remember { mutableStateOf<LegoSet?>(null) }
    val shown = remember(ownedSets, query) {
        if (query.isEmpty()) ownedSets
        else ownedSets.filter { it.name.contains(query, true) || it.setNum.contains(query, true) }
    }
    CollectionList(listState) {
        item {
            StatsRow(
                groupDigits(totalSets) to stringResource(R.string.collection_stat_sets),
                groupDigits(ownedSets.sumOf { it.numParts * (copies[it.setNum] ?: 1) }) to stringResource(R.string.collection_stat_set_parts)
            )
        }
        when {
            ownedSets.isEmpty() -> item { CollectionEmpty(onOpenSearch) }
            shown.isEmpty() -> item { NothingFound() }
            else -> items(shown, key = { it.setNum }) { set ->
                val count = copies[set.setNum] ?: 1
                SetRow(
                    set = set,
                    count = count,
                    onClick = { viewModel.selectSet(set) },
                    onUpdateCount = { viewModel.setOwnedSetQuantity(set.setNum, it) },
                    onDelete = { setToRemove = set }
                )
            }
        }
    }
    setToRemove?.let { set ->
        LiftDialog(title = stringResource(R.string.collection_remove_set_title), onDismiss = { setToRemove = null }) {
            Text(
                stringResource(R.string.collection_remove_set_text, set.name.ifBlank { set.setNum }),
                style = LiftTheme.type.body, color = LiftTheme.colors.muted
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.align(Alignment.End)) {
                PillButton(stringResource(R.string.common_cancel), { setToRemove = null }, style = PillStyle.Secondary, height = 40.dp)
                PillButton(stringResource(R.string.common_remove), {
                    viewModel.toggleSetInCollection(set)
                    setToRemove = null
                }, style = PillStyle.Danger, icon = LiftIcons.Trash, height = 40.dp)
            }
        }
    }
}

@Composable
private fun PartsTab(
    projectViewModel: ProjectViewModel,
    userParts: List<UserPart>,
    query: String,
    listState: LazyListState,
    onOpenSearch: () -> Unit
) {
    val stacked = remember(userParts) {
        userParts.groupBy { it.partNum to it.colorName }.map { (_, group) -> group.first().copy(quantity = group.sumOf { it.quantity }) }
    }
    val shown = remember(stacked, query) {
        if (query.isEmpty()) stacked
        else stacked.filter { it.name.contains(query, true) || it.partNum.contains(query, true) || it.colorName.contains(query, true) }
    }
    var selecting by rememberSaveable { mutableStateOf(false) }
    var selected by remember { mutableStateOf(setOf<String>()) }
    var confirmDelete by remember { mutableStateOf(false) }
    fun keyOf(p: UserPart) = "${p.partNum}|${p.colorName}"
    LaunchedEffect(userParts.isEmpty()) { if (userParts.isEmpty()) { selecting = false; selected = emptySet() } }

    CollectionList(listState) {
        item {
            StatsRow(
                groupDigits(userParts.sumOf { it.quantity }) to stringResource(R.string.collection_stat_loose),
                groupDigits(stacked.size) to stringResource(R.string.collection_stat_lots)
            )
        }
        if (userParts.isNotEmpty()) item {
            SelectionBar(
                selecting = selecting,
                count = selected.size,
                allSelected = shown.isNotEmpty() && shown.all { keyOf(it) in selected },
                onStart = { selecting = true },
                onToggleAll = {
                    val keys = shown.map { keyOf(it) }.toSet()
                    selected = if (keys.all { it in selected }) selected - keys else selected + keys
                },
                onDelete = { confirmDelete = true },
                onCancel = { selecting = false; selected = emptySet() }
            )
        }
        when {
            userParts.isEmpty() -> item { CollectionEmpty(onOpenSearch) }
            shown.isEmpty() -> item { NothingFound() }
            else -> items(shown, key = { keyOf(it) }) { part ->
                UserPartRow(
                    part = part,
                    selecting = selecting,
                    checked = keyOf(part) in selected,
                    onToggle = { selected = if (keyOf(part) in selected) selected - keyOf(part) else selected + keyOf(part) },
                    onDelete = {
                        userParts.filter { it.partNum == part.partNum && it.colorName == part.colorName }
                            .forEach { projectViewModel.deleteUserPart(it) }
                    },
                    onUpdateQty = { qty -> projectViewModel.addUserPart(part.copy(quantity = qty)) }
                )
            }
        }
    }

    if (confirmDelete) {
        val n = selected.size
        LiftDialog(title = stringResource(R.string.collection_delete_parts_title, n), onDismiss = { confirmDelete = false }) {
            Text(stringResource(R.string.collection_delete_parts_text), style = LiftTheme.type.body, color = LiftTheme.colors.muted)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.align(Alignment.End)) {
                PillButton(stringResource(R.string.common_cancel), { confirmDelete = false }, style = PillStyle.Secondary, height = 40.dp)
                PillButton(stringResource(R.string.common_remove), {
                    projectViewModel.deleteUserParts(userParts.filter { keyOf(it) in selected })
                    selected = emptySet()
                    selecting = false
                    confirmDelete = false
                }, style = PillStyle.Danger, icon = LiftIcons.Trash, height = 40.dp)
            }
        }
    }
}

@Composable
private fun SelectionBar(
    selecting: Boolean,
    count: Int,
    allSelected: Boolean,
    onStart: () -> Unit,
    onToggleAll: () -> Unit,
    onDelete: () -> Unit,
    onCancel: () -> Unit
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!selecting) {
            Spacer(Modifier.weight(1f))
            PillButton(stringResource(R.string.collection_select), onStart, icon = LiftIcons.Checkc, style = PillStyle.Secondary, height = 36.dp)
        } else {
            PillButton(
                stringResource(if (allSelected) R.string.collection_select_none else R.string.collection_select_all),
                onToggleAll, style = PillStyle.Secondary, height = 36.dp
            )
            Text(stringResource(R.string.collection_selected, count), style = LiftTheme.type.caption, color = LiftTheme.colors.muted, modifier = Modifier.weight(1f), maxLines = 1)
            PillButton(stringResource(R.string.common_cancel), onCancel, style = PillStyle.Secondary, height = 36.dp)
            PillButton(stringResource(R.string.common_remove), onDelete, style = PillStyle.Danger, enabled = count > 0, height = 36.dp)
        }
    }
}

@Composable
private fun AllPartsTab(viewModel: RebrickableViewModel, query: String, onOpenSearch: () -> Unit) {
    val totalParts by viewModel.totalPartsCount.collectAsState()
    val all = viewModel.collectionAllParts
    val shown = remember(all, query) {
        if (query.isEmpty()) all
        else all.filter { it.part.name.contains(query, true) || it.part.partNum.contains(query, true) || it.color.name.contains(query, true) }
    }
    if (viewModel.isCollectionPartsLoading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = LiftTheme.accent)
        }
        return
    }
    CollectionList(rememberLazyListState()) {
        item {
            StatsRow(
                groupDigits(totalParts) to stringResource(R.string.collection_stat_total),
                groupDigits(all.size) to stringResource(R.string.collection_stat_unique)
            )
        }
        when {
            all.isEmpty() -> item { CollectionEmpty(onOpenSearch) }
            shown.isEmpty() -> item { NothingFound() }
            else -> items(shown) { usage -> AllPartRow(usage) }
        }
    }
}

@Composable
private fun CollectionList(state: LazyListState, content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = state,
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 16.dp + LocalBottomBarSpace.current),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content
    )
}

@Composable
private fun StatsRow(first: Pair<String, String>, second: Pair<String, String>) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        listOf(first, second).forEach { (value, label) ->
            LiftCard(Modifier.weight(1f), padding = 0.dp) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(value, style = LiftTheme.type.number, color = LiftTheme.colors.text, maxLines = 1)
                    Text(label, style = LiftTheme.type.caption, color = LiftTheme.colors.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun SetRow(set: LegoSet, count: Int, onClick: () -> Unit, onUpdateCount: (Int) -> Unit, onDelete: () -> Unit) {
    val c = LiftTheme.colors
    LiftCard(Modifier.fillMaxWidth(), onClick = onClick, padding = 0.dp) {
        Row(
            Modifier.padding(start = 14.dp, top = 14.dp, bottom = 14.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            LiftPicture(set.setImgUrl, 72)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(set.name.ifBlank { set.setNum }, style = LiftTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(if (set.year > 0) "${set.setNum} · ${set.year}" else set.setNum, style = LiftTheme.type.caption, color = c.muted, maxLines = 1)
                Text(stringResource(R.string.collection_set_parts, groupDigits(set.numParts)), style = LiftTheme.type.caption, color = c.muted, maxLines = 1)
                StepperPill(
                    value = count,
                    onMinus = { if (count > 1) onUpdateCount(count - 1) },
                    onPlus = { onUpdateCount(count + 1) },
                    minusEnabled = count > 1,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            Box(
                Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onDelete),
                contentAlignment = Alignment.Center
            ) {
                Icon(LiftIcons.Trash, contentDescription = stringResource(R.string.collection_remove_set_title), tint = c.error, modifier = Modifier.size(22.dp))
            }
        }
    }
}

@Composable
private fun UserPartRow(
    part: UserPart,
    selecting: Boolean,
    checked: Boolean,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    onUpdateQty: (Int) -> Unit
) {
    val c = LiftTheme.colors
    LiftCard(
        Modifier.fillMaxWidth().then(if (checked) Modifier.border(2.dp, LiftTheme.accent, LiftShapes.card) else Modifier),
        onClick = if (selecting) onToggle else null,
        padding = 0.dp
    ) {
        Row(
            Modifier.padding(start = 14.dp, top = 14.dp, bottom = 14.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            LiftPicture(part.imageUrl, 72)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(part.name, style = LiftTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                LiftColourLine(part.colorRgb, part.colorName)
                Text(stringResource(R.string.collection_part_id, part.partNum), style = LiftTheme.type.caption, color = c.muted, maxLines = 1)
                PartWarning(part.imageUrl, part.colorName, part.isColorError)
                if (selecting) Text(stringResource(R.string.collection_qty, part.quantity), style = LiftTheme.type.caption, color = c.muted)
                else StepperPill(
                    value = part.quantity,
                    onMinus = { if (part.quantity > 1) onUpdateQty(part.quantity - 1) },
                    onPlus = { onUpdateQty(part.quantity + 1) },
                    minusEnabled = part.quantity > 1,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            if (selecting) Box(
                Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onToggle),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier.size(26.dp).clip(CircleShape)
                        .background(if (checked) LiftTheme.accent else Color.Transparent)
                        .border(2.dp, if (checked) LiftTheme.accent else c.rim, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (checked) Icon(LiftIcons.Check, contentDescription = null, tint = c.onAccent, modifier = Modifier.size(16.dp))
                }
            } else Box(
                Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onDelete),
                contentAlignment = Alignment.Center
            ) {
                Icon(LiftIcons.Trash, contentDescription = stringResource(R.string.collection_remove_part), tint = c.error, modifier = Modifier.size(22.dp))
            }
        }
    }
}

@Composable
private fun AllPartRow(usage: PartUsage) {
    val c = LiftTheme.colors
    LiftCard(Modifier.fillMaxWidth(), padding = 0.dp) {
        Row(
            Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            LiftPicture(usage.part.partImgUrl, 56)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(usage.part.name, style = LiftTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                LiftColourLine(usage.color.rgb, "${usage.color.name} · ${stringResource(R.string.collection_part_id, usage.part.partNum)}")
                PartWarning(usage.part.partImgUrl, usage.color.name, usage.isColorError)
            }
            Text("×${groupDigits(usage.quantity)}", style = LiftTheme.type.body.copy(fontFamily = LiftTheme.type.number.fontFamily, fontWeight = FontWeight.Medium), color = c.text, modifier = Modifier.padding(end = 4.dp))
        }
    }
}

@Composable
internal fun LiftPicture(url: String?, sizeDp: Int) {
    val c = LiftTheme.colors
    Box(
        Modifier.size(sizeDp.dp).clip(LiftShapes.small).background(c.picturePlate),
        contentAlignment = Alignment.Center
    ) {
        if (url.isNullOrBlank() || url == "none") {
            Icon(LiftIcons.Collection, contentDescription = null, tint = Color(0xFF8A9099), modifier = Modifier.size((sizeDp / 2.4f).dp))
        } else {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current).data(url).crossfade(true).size(200, 200).build(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().padding(6.dp)
            )
        }
    }
}

@Composable
internal fun LiftColourLine(rgb: String, text: String) {
    val c = LiftTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        val colour = try { Color(android.graphics.Color.parseColor("#$rgb")) } catch (_: Exception) { Color.Gray }
        Box(Modifier.size(12.dp).clip(CircleShape).background(colour).border(1.dp, c.text.copy(alpha = 0.3f), CircleShape))
        Text(text, style = LiftTheme.type.caption, color = c.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun PartWarning(imageUrl: String?, colourName: String, isColorError: Boolean) {
    val unknown = imageUrl.isNullOrBlank() || imageUrl == "none" || colourName.contains("Unknown", ignoreCase = true)
    val (text, tint) = when {
        unknown -> stringResource(R.string.collection_unknown_custom) to LiftTheme.colors.muted
        isColorError -> stringResource(R.string.collection_variant_colour) to Color(0xFFFFA000)
        else -> return
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(LiftIcons.Warn, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
        Text(text, style = LiftTheme.type.caption, color = tint, maxLines = 1)
    }
}

@Composable
private fun CollectionEmpty(onOpenSearch: () -> Unit) {
    val c = LiftTheme.colors
    Column(
        Modifier.fillMaxWidth().padding(top = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(LiftIcons.Collection, contentDescription = null, tint = LiftTheme.accentInk, modifier = Modifier.size(40.dp))
        Text(stringResource(R.string.collection_empty), style = LiftTheme.type.heading, color = c.text, textAlign = TextAlign.Center)
        Text(stringResource(R.string.collection_empty_sub), style = LiftTheme.type.caption, color = c.muted, textAlign = TextAlign.Center)
        PillButton(stringResource(R.string.collection_find_online), onClick = onOpenSearch, icon = LiftIcons.Globe)
    }
}

@Composable
private fun NothingFound() {
    Text(
        stringResource(R.string.collection_nothing_found),
        style = LiftTheme.type.body, color = LiftTheme.colors.muted, textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(top = 32.dp)
    )
}

internal fun groupDigits(n: Int): String {
    val s = kotlin.math.abs(n).toString().reversed().chunked(3).joinToString(" ").reversed()
    return if (n < 0) "-$s" else s
}

@Composable
fun CollectionExportDialog(onDismiss: () -> Unit, onExport: (ExportKind) -> Unit) {
    CompositionLocalProvider(LocalLiftSection provides LiftSection.Collection) {
        LiftDialog(title = stringResource(R.string.collection_export), onDismiss = onDismiss) {
            Text(stringResource(R.string.collection_export_choose), style = LiftTheme.type.caption, color = LiftTheme.colors.muted)
            ListGroup {
                ExportRow(stringResource(R.string.collection_export_liftarm), stringResource(R.string.collection_export_liftarm_sub), LiftIcons.Collection) { onExport(ExportKind.LIFTARM_CSV) }
                ListDivider()
                ExportRow(stringResource(R.string.collection_export_bl_all), stringResource(R.string.collection_export_bl_all_sub), LiftIcons.File) { onExport(ExportKind.BRICKLINK_ALL_XML) }
                ListDivider()
                ExportRow(stringResource(R.string.collection_export_bl_sets), stringResource(R.string.collection_export_bl_sets_sub), LiftIcons.File) { onExport(ExportKind.BRICKLINK_SETS_XML) }
                ListDivider()
                ExportRow(stringResource(R.string.collection_export_bsx), stringResource(R.string.collection_export_bl_all_sub), LiftIcons.Zip) { onExport(ExportKind.BRICKSTORE_ALL_BSX) }
                ListDivider()
                ExportRow(stringResource(R.string.collection_export_rb_parts), stringResource(R.string.collection_export_bl_all_sub), LiftIcons.Doc) { onExport(ExportKind.REBRICKABLE_PARTS_CSV) }
                ListDivider()
                ExportRow(stringResource(R.string.collection_export_rb_sets), stringResource(R.string.collection_export_rb_sets_sub), LiftIcons.Doc) { onExport(ExportKind.REBRICKABLE_SETS_CSV) }
            }
        }
    }
}

@Composable
private fun ExportRow(title: String, subtitle: String, icon: ImageVector, onClick: () -> Unit) {
    ListRow(title, subtitle = subtitle, icon = icon, onClick = onClick)
}

@Composable
fun ImportProgressDialog(progress: Int, total: Int, status: String, eta: String) {
    CompositionLocalProvider(LocalLiftSection provides LiftSection.Collection) {
        val c = LiftTheme.colors
        androidx.compose.ui.window.Dialog(
            onDismissRequest = {},
            properties = androidx.compose.ui.window.DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
        ) {
            Column(
                Modifier.fillMaxWidth().clip(androidx.compose.foundation.shape.RoundedCornerShape(28.dp)).background(c.card)
                    .border(1.dp, c.rim, androidx.compose.foundation.shape.RoundedCornerShape(28.dp)).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(stringResource(R.string.collection_import_progress), style = LiftTheme.type.heading, color = c.text)
                com.draxilmotion.liftarm.ui.design.BeamProgress(fraction = if (total > 0) progress.toFloat() / total else 0f)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.collection_import_items, progress, total), style = LiftTheme.type.body, color = c.text, modifier = Modifier.weight(1f))
                    if (eta.isNotBlank()) Text(stringResource(R.string.collection_import_eta, eta), style = LiftTheme.type.caption, color = LiftTheme.accentInk)
                }
                if (status.isNotBlank()) Text(status, style = LiftTheme.type.caption, color = c.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(stringResource(R.string.collection_import_keep_open), style = LiftTheme.type.caption, color = c.muted)
            }
        }
    }
}

@Composable
fun ExportStatusDialog(message: String, onDismiss: () -> Unit) {
    CompositionLocalProvider(LocalLiftSection provides LiftSection.Collection) {
        LiftDialog(title = stringResource(R.string.collection_export), onDismiss = onDismiss) {
            Text(message, style = LiftTheme.type.body, color = LiftTheme.colors.muted)
            PillButton(stringResource(R.string.common_ok), onDismiss, height = 40.dp, modifier = Modifier.align(Alignment.End))
        }
    }
}

@Composable
fun UnsupportedFileDialog(fileName: String, onDismiss: () -> Unit) {
    CompositionLocalProvider(LocalLiftSection provides LiftSection.Collection) {
        LiftDialog(title = stringResource(R.string.collection_unsupported_title), onDismiss = onDismiss) {
            Text(stringResource(R.string.collection_unsupported_text, fileName), style = LiftTheme.type.body, color = LiftTheme.colors.muted)
            PillButton(stringResource(R.string.common_ok), onDismiss, height = 40.dp, modifier = Modifier.align(Alignment.End))
        }
    }
}
