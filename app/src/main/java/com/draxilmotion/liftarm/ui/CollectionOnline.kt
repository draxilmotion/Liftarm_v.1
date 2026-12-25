package com.draxilmotion.liftarm.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.draxilmotion.liftarm.R
import com.draxilmotion.liftarm.data.LegoColor
import com.draxilmotion.liftarm.data.LegoSet
import com.draxilmotion.liftarm.data.PartUsage
import com.draxilmotion.liftarm.data.PartUsageSearch
import com.draxilmotion.liftarm.data.UserPart
import com.draxilmotion.liftarm.ui.design.LiftCard
import com.draxilmotion.liftarm.ui.design.LiftChip
import com.draxilmotion.liftarm.ui.design.LiftDialog
import com.draxilmotion.liftarm.ui.design.LiftIcons
import com.draxilmotion.liftarm.ui.design.LiftSearchField
import com.draxilmotion.liftarm.ui.design.LocalBottomBarSpace
import com.draxilmotion.liftarm.ui.design.PillButton
import com.draxilmotion.liftarm.ui.design.PillStyle
import com.draxilmotion.liftarm.ui.design.RoundIconButton
import com.draxilmotion.liftarm.ui.design.ScreenHeader
import com.draxilmotion.liftarm.ui.design.SectionLabel
import com.draxilmotion.liftarm.ui.design.SegmentedTabs
import com.draxilmotion.liftarm.ui.design.StepperPill
import com.draxilmotion.liftarm.ui.theme.LiftSection
import com.draxilmotion.liftarm.ui.theme.LiftShapes
import com.draxilmotion.liftarm.ui.theme.LiftTheme
import com.draxilmotion.liftarm.ui.theme.LocalLiftSection

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FindOnlineScreen(
    viewModel: RebrickableViewModel,
    projectViewModel: ProjectViewModel,
    setsListState: LazyListState,
    partsListState: LazyListState,
    onBack: () -> Unit
) {
    CompositionLocalProvider(LocalLiftSection provides LiftSection.Collection) {
        val c = LiftTheme.colors
        val context = LocalContext.current
        val query by viewModel.searchQuery.collectAsState()
        val ownedSets by viewModel.ownedSets.collectAsState()
        val copies by viewModel.ownedSetQuantities.collectAsState()
        val userParts by projectViewModel.userParts.collectAsState()
        val isSets = viewModel.searchMode == "Sets"
        var partToAdd by remember { mutableStateOf<PartUsageSearch?>(null) }
        var setToRemove by remember { mutableStateOf<LegoSet?>(null) }
        val filtersOn = viewModel.themeFilter != null || viewModel.yearFilter != null

        BackHandler(onBack = onBack)

        Column(Modifier.fillMaxSize().background(c.bg).statusBarsPadding()) {
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Spacer(Modifier.height(8.dp))
                ScreenHeader(stringResource(R.string.online_title), onBack = onBack)
                OnlineSearchField(
                    value = query,
                    onValueChange = { viewModel.onSearchQueryChanged(it) },
                    onSearch = { viewModel.searchSets(query) },
                    placeholder = stringResource(R.string.online_search_hint)
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SegmentedTabs(
                        items = listOf(stringResource(R.string.tab_sets), stringResource(R.string.tab_parts)),
                        selectedIndex = if (isSets) 0 else 1,
                        onSelect = { viewModel.toggleSearchMode(if (it == 0) "Sets" else "Parts") },
                        modifier = Modifier.weight(1f)
                    )
                    Box {
                        RoundIconButton(LiftIcons.Sliders, stringResource(R.string.online_filters), onClick = { viewModel.showSearchFilters = true }, size = 48.dp)
                        if (filtersOn) Box(Modifier.align(Alignment.TopEnd).padding(4.dp).size(10.dp).clip(CircleShape).background(LiftTheme.accent))
                    }
                }
            }
            Spacer(Modifier.height(16.dp))

            val empty = if (isSets) viewModel.searchResult.isEmpty() else viewModel.partsSearchResult.isEmpty()
            when {
                viewModel.isLoading -> Box(Modifier.fillMaxWidth().padding(top = 40.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = LiftTheme.accent)
                }
                viewModel.errorMessage != null -> OnlineMessage(
                    viewModel.errorMessage!!,
                    buttonText = stringResource(R.string.common_retry),
                    onButton = { viewModel.searchSets(query) }
                )
                empty -> OnlineMessage(
                    if (query.isEmpty()) stringResource(if (isSets) R.string.online_hint_sets else R.string.online_hint_parts)
                    else stringResource(R.string.online_nothing_found)
                )
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    state = if (isSets) setsListState else partsListState,
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 16.dp + LocalBottomBarSpace.current),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (isSets) {
                        items(viewModel.searchResult) { set ->
                            val owned = ownedSets.any { it.setNum == set.setNum }
                            val count = copies[set.setNum] ?: 1
                            OnlineRow(
                                imageUrl = set.setImgUrl,
                                title = set.name.ifBlank { set.setNum },
                                lines = listOfNotNull(
                                    set.setNum,
                                    set.year.takeIf { it > 0 }?.toString(),
                                    stringResource(R.string.collection_set_parts, groupDigits(set.numParts))
                                ),
                                onClick = { viewModel.selectSet(set) }
                            ) {
                                if (owned) {
                                    StepperPill(
                                        value = count,
                                        onMinus = { if (count > 1) viewModel.setOwnedSetQuantity(set.setNum, count - 1) else setToRemove = set },
                                        onPlus = { viewModel.setOwnedSetQuantity(set.setNum, count + 1) }
                                    )
                                } else {
                                    HeartButton(stringResource(R.string.online_add_set)) { viewModel.toggleSetInCollection(set) }
                                }
                            }
                        }
                    } else {
                        items(viewModel.partsSearchResult) { part ->
                            val lots = userParts.filter { it.partNum == part.partNum }
                            OnlineRow(
                                imageUrl = part.partImgUrl,
                                title = part.name,
                                lines = listOfNotNull(
                                    stringResource(R.string.collection_part_id, part.partNum),
                                    part.yearFrom?.let { from ->
                                        val to = part.yearTo?.takeIf { it != from }
                                        stringResource(R.string.online_released, if (to != null) "$from – $to" else "$from")
                                    }
                                ),
                                onClick = { partToAdd = part }
                            ) {
                                if (lots.size == 1) {
                                    val lot = lots.first()
                                    StepperPill(
                                        value = lot.quantity,
                                        onMinus = { if (lot.quantity > 1) projectViewModel.addUserPart(lot.copy(quantity = lot.quantity - 1)) },
                                        onPlus = { projectViewModel.addUserPart(lot.copy(quantity = lot.quantity + 1)) },
                                        minusEnabled = lot.quantity > 1
                                    )
                                } else {
                                    HeartButton(stringResource(R.string.online_add_part), filled = lots.isNotEmpty()) { partToAdd = part }
                                }
                            }
                        }
                    }
                    if (viewModel.isMoreAvailable) {
                        item {
                            Box(Modifier.fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) {
                                if (viewModel.isNextPageLoading) CircularProgressIndicator(Modifier.size(24.dp), color = LiftTheme.accent)
                                else PillButton(stringResource(R.string.online_load_more), { viewModel.loadMore() }, style = PillStyle.Secondary, height = 40.dp)
                            }
                        }
                    }
                }
            }
        }

        partToAdd?.let { part ->
            LaunchedEffect(part.partNum) { viewModel.fetchPartColors(part.partNum) }
            AddPartSheet(
                title = part.name,
                partNum = part.partNum,
                imageUrl = part.partImgUrl,
                subtitle = null,
                colours = viewModel.partColors,
                coloursLoading = viewModel.isPartColorsLoading,
                setColour = null,
                initialQuantity = 1,
                unknownColour = unknownColour(viewModel),
                buttonText = stringResource(R.string.online_add_to_collection),
                onDismiss = { partToAdd = null },
                onShowAllColours = null,
                onConfirm = { qty, colour ->
                    projectViewModel.addUserPart(
                        UserPart(
                            partNum = part.partNum,
                            name = part.name,
                            quantity = qty,
                            colorId = colour.id.toString(),
                            colorName = colour.name,
                            colorRgb = colour.rgb,
                            imageUrl = part.partImgUrl,
                            elementId = null
                        )
                    )
                    com.draxilmotion.liftarm.ui.design.LiftNotice.show(context.getString(R.string.online_added), com.draxilmotion.liftarm.ui.design.LiftNotice.Kind.SUCCESS)
                    partToAdd = null
                }
            )
        }

        setToRemove?.let { set -> RemoveSetDialog(set, onDismiss = { setToRemove = null }, onRemove = { viewModel.toggleSetInCollection(set); setToRemove = null }) }

        if (viewModel.showSearchFilters) {
            FiltersSheet(
                viewModel = viewModel,
                onDismiss = { viewModel.showSearchFilters = false },
                onApply = {
                    viewModel.showSearchFilters = false
                    viewModel.performSearch()
                }
            )
        }
    }
}

@Composable
private fun OnlineSearchField(value: String, onValueChange: (String) -> Unit, onSearch: () -> Unit, placeholder: String) {
    val c = LiftTheme.colors
    val focus = LocalFocusManager.current
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = LiftTheme.type.body.copy(color = c.text),
        cursorBrush = SolidColor(LiftTheme.accent),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch(); focus.clearFocus() }),
        modifier = Modifier.fillMaxWidth(),
        decorationBox = { inner ->
            Row(
                Modifier.height(52.dp).clip(LiftShapes.pill).background(c.card)
                    .border(1.5.dp, LiftTheme.accent.copy(alpha = 0.7f), LiftShapes.pill).padding(start = 16.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(LiftIcons.Search, contentDescription = null, tint = c.muted, modifier = Modifier.size(20.dp))
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) Text(placeholder, style = LiftTheme.type.body, color = c.muted, maxLines = 1)
                    inner()
                }
                if (value.isNotEmpty()) {
                    Box(Modifier.size(40.dp).clip(CircleShape).clickable { onValueChange("") }, contentAlignment = Alignment.Center) {
                        Icon(LiftIcons.X, contentDescription = stringResource(R.string.online_clear), tint = c.muted, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    )
}

@Composable
private fun OnlineRow(imageUrl: String?, title: String, lines: List<String>, onClick: () -> Unit, action: @Composable () -> Unit) {
    val c = LiftTheme.colors
    LiftCard(Modifier.fillMaxWidth(), onClick = onClick, padding = 0.dp) {
        Row(
            Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            LiftPicture(imageUrl, 72)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = LiftTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = c.text, maxLines = 3, overflow = TextOverflow.Ellipsis)
                lines.forEach { Text(it, style = LiftTheme.type.caption, color = c.muted, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
            action()
        }
    }
}

@Composable
private fun HeartButton(description: String, filled: Boolean = false, onClick: () -> Unit) {
    val ink = LiftTheme.accentInk
    Box(
        Modifier.size(48.dp).clip(CircleShape)
            .background(LiftTheme.accent.copy(alpha = if (filled) 0.30f else 0.14f))
            .border(1.dp, LiftTheme.accent.copy(alpha = 0.5f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(LiftIcons.Heart, contentDescription = description, tint = ink, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun OnlineMessage(text: String, buttonText: String? = null, onButton: () -> Unit = {}) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(text, style = LiftTheme.type.body, color = LiftTheme.colors.muted, textAlign = TextAlign.Center)
        if (buttonText != null) PillButton(buttonText, onButton, style = PillStyle.Secondary, height = 40.dp, icon = LiftIcons.Refresh)
    }
}

@Composable
private fun RemoveSetDialog(set: LegoSet, onDismiss: () -> Unit, onRemove: () -> Unit) {
    LiftDialog(title = stringResource(R.string.collection_remove_set_title), onDismiss = onDismiss) {
        Text(stringResource(R.string.collection_remove_set_text, set.name.ifBlank { set.setNum }), style = LiftTheme.type.body, color = LiftTheme.colors.muted)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.align(Alignment.End)) {
            PillButton(stringResource(R.string.common_cancel), onDismiss, style = PillStyle.Secondary, height = 40.dp)
            PillButton(stringResource(R.string.common_remove), onRemove, style = PillStyle.Danger, icon = LiftIcons.Trash, height = 40.dp)
        }
    }
}

private fun unknownColour(viewModel: RebrickableViewModel): LegoColor =
    viewModel.legoColors.firstOrNull { it.id == -1 } ?: LegoColor(id = -1, name = "[Unknown]", rgb = "0033B2", isTransparent = false)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SetPageScreen(viewModel: RebrickableViewModel, projectViewModel: ProjectViewModel) {
    val set = viewModel.selectedSet ?: return
    CompositionLocalProvider(LocalLiftSection provides LiftSection.Collection) {
        val c = LiftTheme.colors
        val context = LocalContext.current
        val ownedSets by viewModel.ownedSets.collectAsState()
        val copies by viewModel.ownedSetQuantities.collectAsState()
        val owned = ownedSets.any { it.setNum == set.setNum }
        var newCopies by remember(set.setNum) { mutableIntStateOf(1) }
        var partToAdd by remember { mutableStateOf<PartUsage?>(null) }
        var showAllColours by remember { mutableStateOf(false) }
        var confirmRemove by remember { mutableStateOf(false) }

        BackHandler { viewModel.clearSelection() }

        LazyColumn(
            modifier = Modifier.fillMaxSize().background(c.bg).statusBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 16.dp + LocalBottomBarSpace.current),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { ScreenHeader(set.name.ifBlank { set.setNum }, onBack = { viewModel.clearSelection() }) }
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(top = 8.dp)) {
                    LiftPicture(set.setImgUrl, 112)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(set.name.ifBlank { set.setNum }, style = LiftTheme.type.screenTitle, color = c.text, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        Text(
                            listOfNotNull(set.setNum, set.year.takeIf { it > 0 }?.toString(), stringResource(R.string.collection_set_parts, groupDigits(set.numParts))).joinToString(" · "),
                            style = LiftTheme.type.caption, color = c.muted
                        )
                    }
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                    if (owned) {
                        val count = copies[set.setNum] ?: 1
                        StepperPill(
                            value = count,
                            onMinus = { if (count > 1) viewModel.setOwnedSetQuantity(set.setNum, count - 1) else confirmRemove = true },
                            onPlus = { viewModel.setOwnedSetQuantity(set.setNum, count + 1) }
                        )
                        PillButton(stringResource(R.string.online_in_collection), onClick = {}, icon = LiftIcons.Check, style = PillStyle.Secondary, modifier = Modifier.weight(1f), height = 52.dp)
                    } else {
                        StepperPill(value = newCopies, onMinus = { if (newCopies > 1) newCopies-- }, onPlus = { newCopies++ }, minusEnabled = newCopies > 1)
                        PillButton(stringResource(R.string.online_add_to_collection), onClick = { viewModel.addSetToCollection(set, newCopies) }, modifier = Modifier.weight(1f), height = 52.dp)
                    }
                }
            }
            if (viewModel.selectedSetImages.isNotEmpty()) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(viewModel.selectedSetImages) { url ->
                            Box(Modifier.size(84.dp).clip(LiftShapes.small).background(c.picturePlate)) {
                                AsyncImage(
                                    model = ImageRequest.Builder(LocalContext.current).data(url).crossfade(true).size(240, 240).build(),
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize().padding(4.dp)
                                )
                            }
                        }
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 4.dp)) {
                    SectionLabel(stringResource(R.string.online_view_on))
                    val clean = set.setNum.split("-")[0]
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        LinkChip("LEGO") { openUrlSafely(context, "https://www.lego.com/en-us/product/$clean") }
                        LinkChip("BrickLink") { openUrlSafely(context, "https://www.bricklink.com/v2/search.page?q=${set.setNum}") }
                        LinkChip("Brickset") { openUrlSafely(context, "https://brickset.com/sets/${set.setNum}") }
                        LinkChip("Rebrickable") { openUrlSafely(context, "https://rebrickable.com/sets/${set.setNum}") }
                    }
                }
            }
            item { SectionLabel(stringResource(R.string.online_inventory), Modifier.padding(top = 8.dp)) }
            when {
                viewModel.isDetailLoading -> item {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = LiftTheme.accent) }
                }
                viewModel.detailErrorMessage != null -> item {
                    OnlineMessage(viewModel.detailErrorMessage!!, stringResource(R.string.common_retry)) { viewModel.selectSet(set) }
                }
                else -> items(viewModel.selectedSetParts) { usage ->
                    InventoryRow(usage) { showAllColours = false; partToAdd = usage }
                }
            }
        }

        partToAdd?.let { usage ->
            if (showAllColours) LaunchedEffect(usage.part.partNum) { viewModel.fetchPartColors(usage.part.partNum) }
            val setColour = LegoColor(id = usage.color.id, name = usage.color.name, rgb = usage.color.rgb, isTransparent = false)
            AddPartSheet(
                title = usage.part.name,
                partNum = usage.part.partNum,
                imageUrl = usage.part.partImgUrl,
                subtitle = stringResource(R.string.online_in_this_set, usage.quantity),
                colours = if (showAllColours) viewModel.partColors else emptyList(),
                coloursLoading = showAllColours && viewModel.isPartColorsLoading,
                setColour = setColour,
                initialQuantity = usage.quantity,
                unknownColour = unknownColour(viewModel),
                buttonText = stringResource(R.string.online_add_to_loose),
                onDismiss = { partToAdd = null },
                onShowAllColours = if (showAllColours) null else ({ showAllColours = true }),
                onConfirm = { qty, colour ->
                    projectViewModel.addUserPart(
                        UserPart(
                            partNum = usage.part.partNum,
                            name = usage.part.name,
                            quantity = qty,
                            colorId = colour.id.toString(),
                            colorName = colour.name,
                            colorRgb = colour.rgb,
                            imageUrl = usage.part.partImgUrl,
                            elementId = if (colour.id == usage.color.id) usage.elementId else null
                        )
                    )
                    com.draxilmotion.liftarm.ui.design.LiftNotice.show(context.getString(R.string.online_added), com.draxilmotion.liftarm.ui.design.LiftNotice.Kind.SUCCESS)
                    partToAdd = null
                }
            )
        }

        if (confirmRemove) RemoveSetDialog(set, onDismiss = { confirmRemove = false }, onRemove = { viewModel.toggleSetInCollection(set); confirmRemove = false })
    }
}

@Composable
private fun LinkChip(text: String, onClick: () -> Unit) {
    val c = LiftTheme.colors
    Row(
        Modifier.height(40.dp).clip(LiftShapes.pill).background(c.card).border(1.dp, c.rim, LiftShapes.pill)
            .clickable(onClick = onClick).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(text, style = LiftTheme.type.body, color = c.text)
        Icon(LiftIcons.Ext, contentDescription = null, tint = c.muted, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun InventoryRow(usage: PartUsage, onAdd: () -> Unit) {
    val c = LiftTheme.colors
    LiftCard(Modifier.fillMaxWidth(), padding = 0.dp) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            LiftPicture(usage.part.partImgUrl, 56)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(usage.part.name, style = LiftTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                LiftColourLine(usage.color.rgb, "${usage.color.name} · ${stringResource(R.string.collection_part_id, usage.part.partNum)} · ×${usage.quantity}")
            }
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(c.card2).clickable(onClick = onAdd),
                contentAlignment = Alignment.Center
            ) {
                Icon(LiftIcons.Plus, contentDescription = stringResource(R.string.online_add_part), tint = c.text, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddPartSheet(
    title: String,
    partNum: String,
    imageUrl: String?,
    subtitle: String?,
    colours: List<LegoColor>,
    coloursLoading: Boolean,
    setColour: LegoColor?,
    initialQuantity: Int,
    unknownColour: LegoColor,
    buttonText: String,
    onDismiss: () -> Unit,
    onShowAllColours: (() -> Unit)?,
    onConfirm: (Int, LegoColor) -> Unit
) {
    val c = LiftTheme.colors
    var quantity by remember(partNum) { mutableIntStateOf(initialQuantity.coerceAtLeast(1)) }
    var chosen by remember(partNum) { mutableStateOf(setColour) }
    var colourSearch by remember(partNum) { mutableStateOf("") }
    val shown = remember(colours, colourSearch, setColour) {
        colours.filter { it.id != setColour?.id && it.id != unknownColour.id && it.name.contains(colourSearch, ignoreCase = true) }
    }

    LaunchedEffect(colours) {
        if (chosen == null && colours.isNotEmpty()) chosen = colours.first()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = c.card,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { Box(Modifier.padding(top = 10.dp, bottom = 6.dp).size(width = 36.dp, height = 4.dp).clip(CircleShape).background(c.muted.copy(alpha = 0.5f))) }
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                LiftPicture(imageUrl, 72)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(title, style = LiftTheme.type.heading, color = c.text, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    Text(stringResource(R.string.collection_part_id, partNum), style = LiftTheme.type.caption, color = c.muted)
                    if (subtitle != null) Text(subtitle, style = LiftTheme.type.caption, color = c.muted)
                }
                RoundIconButton(LiftIcons.X, stringResource(R.string.online_close), onClick = onDismiss, size = 40.dp)
            }
            SectionLabel(stringResource(if (setColour != null) R.string.online_colour else R.string.online_select_colour), Modifier.padding(top = 4.dp))
            if (setColour == null || onShowAllColours == null) {
                LiftSearchField(colourSearch, { colourSearch = it }, stringResource(R.string.online_search_colour))
            }
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 300.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (setColour != null) item {
                    ColourOption(setColour, stringResource(R.string.online_as_in_set, setColour.name), chosen?.id == setColour.id) { chosen = setColour }
                }
                item { ColourOption(unknownColour, stringResource(R.string.online_unknown_colour), chosen?.id == unknownColour.id, dashed = true) { chosen = unknownColour } }
                if (coloursLoading) item {
                    Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(Modifier.size(24.dp), color = LiftTheme.accent) }
                } else items(shown, key = { it.id }) { colour ->
                    ColourOption(colour, colour.name, chosen?.id == colour.id) { chosen = colour }
                }
                if (onShowAllColours != null) item {
                    Text(
                        stringResource(R.string.online_show_all_colours),
                        style = LiftTheme.type.body, color = LiftTheme.accentInk,
                        modifier = Modifier.clip(LiftShapes.pill).clickable(onClick = onShowAllColours).padding(horizontal = 4.dp, vertical = 10.dp)
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)) {
                StepperPill(quantity, onMinus = { if (quantity > 1) quantity-- }, onPlus = { quantity++ }, minusEnabled = quantity > 1)
                PillButton(buttonText, onClick = { chosen?.let { onConfirm(quantity, it) } }, enabled = chosen != null, modifier = Modifier.weight(1f), height = 52.dp)
            }
        }
    }
}

@Composable
private fun ColourOption(colour: LegoColor, label: String, selected: Boolean, dashed: Boolean = false, onClick: () -> Unit) {
    val c = LiftTheme.colors
    Row(
        Modifier.fillMaxWidth().height(52.dp).clip(LiftShapes.pill)
            .background(if (selected) LiftTheme.accent.copy(alpha = 0.16f) else c.card2)
            .border(1.dp, if (selected) LiftTheme.accent.copy(alpha = 0.7f) else Color.Transparent, LiftShapes.pill)
            .clickable(onClick = onClick).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (dashed) {
            Box(Modifier.size(26.dp).clip(CircleShape).border(1.5.dp, c.muted, CircleShape))
        } else {
            val fill = try { Color(android.graphics.Color.parseColor("#${colour.rgb}")) } catch (_: Exception) { Color.Gray }
            Box(Modifier.size(26.dp).clip(CircleShape).background(fill).border(1.dp, c.text.copy(alpha = 0.3f), CircleShape))
        }
        Text(label, style = LiftTheme.type.body, color = c.text, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (selected) Icon(LiftIcons.Check, contentDescription = null, tint = LiftTheme.accentInk, modifier = Modifier.size(20.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun FiltersSheet(viewModel: RebrickableViewModel, onDismiss: () -> Unit, onApply: () -> Unit) {
    val c = LiftTheme.colors
    val isParts = viewModel.searchMode == "Parts"
    val categories = if (isParts) viewModel.partCategories else viewModel.themes
    var themeSearch by remember { mutableStateOf("") }
    val filtered = remember(categories, themeSearch) {
        if (themeSearch.isBlank()) categories else categories.filter { it.name.contains(themeSearch, ignoreCase = true) }
    }
    val sortOptions = if (isParts) listOf(
        "name" to stringResource(R.string.filters_name_az),
        "-name" to stringResource(R.string.filters_name_za),
        "part_num" to stringResource(R.string.filters_part_number)
    ) else listOf(
        "-num_parts" to stringResource(R.string.filters_largest),
        "num_parts" to stringResource(R.string.filters_smallest),
        "-year" to stringResource(R.string.filters_newest),
        "year" to stringResource(R.string.filters_oldest),
        "set_num" to stringResource(R.string.filters_set_number)
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = c.card,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { Box(Modifier.padding(top = 10.dp, bottom = 6.dp).size(width = 36.dp, height = 4.dp).clip(CircleShape).background(c.muted.copy(alpha = 0.5f))) }
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp)) {
            LazyColumn(Modifier.fillMaxWidth().weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item { Text(stringResource(R.string.filters_title), style = LiftTheme.type.screenTitle, color = c.text) }
                item { SectionLabel(stringResource(R.string.filters_sort), Modifier.padding(top = 8.dp)) }
                item {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        sortOptions.forEach { (code, label) ->
                            LiftChip(label, viewModel.sortOrder == code, { viewModel.updateFilters(code, viewModel.yearFilter, viewModel.themeFilter) })
                        }
                    }
                }
                if (!isParts) {
                    item { SectionLabel(stringResource(R.string.filters_year), Modifier.padding(top = 8.dp)) }
                    item {
                        LiftSearchField(
                            value = viewModel.yearFilter ?: "",
                            onValueChange = { viewModel.updateFilters(viewModel.sortOrder, it.takeIf { y -> y.isNotBlank() }, viewModel.themeFilter) },
                            placeholder = stringResource(R.string.filters_year_hint),
                            icon = LiftIcons.Timer
                        )
                    }
                }
                item { SectionLabel(stringResource(if (isParts) R.string.filters_categories else R.string.filters_themes), Modifier.padding(top = 8.dp)) }
                item { LiftSearchField(themeSearch, { themeSearch = it }, stringResource(if (isParts) R.string.filters_search_categories else R.string.filters_search_themes)) }
                when {
                    viewModel.isThemesLoading -> item {
                        Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(Modifier.size(24.dp), color = LiftTheme.accent) }
                    }
                    categories.isEmpty() -> item {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(stringResource(R.string.filters_none_loaded), style = LiftTheme.type.body, color = c.muted)
                            PillButton(stringResource(R.string.common_retry), { viewModel.fetchThemes() }, style = PillStyle.Secondary, height = 36.dp)
                        }
                    }
                    else -> {
                        item {
                            FilterOption(stringResource(if (isParts) R.string.filters_all_categories else R.string.filters_all_themes), viewModel.themeFilter == null) {
                                viewModel.updateFilters(viewModel.sortOrder, viewModel.yearFilter, null)
                            }
                        }
                        items(filtered, key = { it.id }) { theme ->
                            FilterOption(theme.name, viewModel.themeFilter == theme.id) {
                                viewModel.updateFilters(viewModel.sortOrder, viewModel.yearFilter, theme.id)
                            }
                        }
                    }
                }
            }
            PillButton(stringResource(R.string.filters_apply), onApply, modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 16.dp), height = 52.dp)
        }
    }
}

@Composable
private fun FilterOption(text: String, selected: Boolean, onClick: () -> Unit) {
    val c = LiftTheme.colors
    Row(
        Modifier.fillMaxWidth().clip(LiftShapes.small)
            .background(if (selected) LiftTheme.accent.copy(alpha = 0.16f) else Color.Transparent)
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text, style = LiftTheme.type.body, color = if (selected) LiftTheme.accentInk else c.text, modifier = Modifier.weight(1f))
        if (selected) Icon(LiftIcons.Check, contentDescription = null, tint = LiftTheme.accentInk, modifier = Modifier.size(18.dp))
    }
}
