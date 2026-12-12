package com.crunchy.cero.ui.screens.receipt

import com.crunchy.cero.ui.components.CeroHaptic
import com.crunchy.cero.ui.components.withHaptic
import com.crunchy.cero.ui.components.rememberHaptic
import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.crunchy.cero.R
import com.crunchy.cero.data.local.entity.DEFAULT_CURRENCY
import com.crunchy.cero.ui.components.Avatar
import com.crunchy.cero.ui.components.AvatarStack
import com.crunchy.cero.ui.components.CaptionText
import com.crunchy.cero.ui.components.CeroIcon
import com.crunchy.cero.ui.components.CircleIconButton
import com.crunchy.cero.ui.components.CurrencyPickerSheet
import com.crunchy.cero.ui.components.FailureToast
import com.crunchy.cero.ui.components.ListRow
import com.crunchy.cero.ui.components.PrimaryButton
import com.crunchy.cero.ui.components.SearchField
import com.crunchy.cero.ui.components.TitleSubtitle
import com.crunchy.cero.ui.components.formatCents
import com.crunchy.cero.ui.theme.CeroTheme
import com.crunchy.cero.ui.theme.Sizes
import com.crunchy.cero.ui.theme.Spacing
import kotlin.math.abs

@Composable
fun ReceiptScreen(
    groupId: String,
    modifier: Modifier = Modifier,
    viewModel: ReceiptScreenViewModel = hiltViewModel<ReceiptScreenViewModel, ReceiptScreenViewModel.Factory>(
        creationCallback = { factory -> factory.create(groupId) },
    ),
    onBack: () -> Unit = {},
    onSendSplit: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val untitled = stringResource(R.string.receipt_untitled)
    ReceiptCapture(
        trigger = state.captureRequest,
        newPhotoUri = viewModel::newPhotoUri,
        onImage = viewModel::onImage,
        onCancel = { if (viewModel.onCaptureCancelled()) onBack() },
    )
    when (state.phase) {
        ReceiptPhase.Capturing, ReceiptPhase.Reading -> ReceiptWaiting(
            isReading = state.phase == ReceiptPhase.Reading,
            onBack = onBack,
            modifier = modifier,
        )
        ReceiptPhase.Failed -> ReceiptFailed(
            onBack = onBack,
            onRetake = viewModel::scanAgain,
            onTypeItems = viewModel::typeItemsIn,
            modifier = modifier,
        )
        ReceiptPhase.Review -> ReceiptContent(
            state = state,
            modifier = modifier,
            onBack = onBack,
            onScanAgain = viewModel::scanAgain,
            onToggleEater = viewModel::toggleEater,
            onSelectEveryone = viewModel::selectEveryone,
            onClearEaters = viewModel::clearEaters,
            onModeChange = viewModel::setMode,
            onSelectPerson = viewModel::selectPerson,
            onOpenPicker = viewModel::openPicker,
            onClosePicker = viewModel::closePicker,
            onChooseCurrency = viewModel::openCurrencyPicker,
            onEditItem = viewModel::editItem,
            onNewItem = viewModel::newItem,
            onEditExtras = viewModel::editExtras,
            onEditTotal = viewModel::editTotal,
            onSaveScan = viewModel::saveScanForTraining,
            onSendSplit = { if (viewModel.sendSplit(untitled)) onSendSplit() },
        )
    }
    state.edit?.let { edit -> ReceiptEditor(edit = edit, state = state, viewModel = viewModel) }
    if (state.isPickingCurrency) {
        CurrencyPickerSheet(
            selected = state.currency,
            onSelect = viewModel::selectCurrency,
            onDismiss = viewModel::closeCurrencyPicker,
        )
    }
}

private val LocalReceiptCurrency = staticCompositionLocalOf { DEFAULT_CURRENCY }

@Composable
private fun ReceiptEditor(edit: ReceiptEdit, state: ReceiptUiState, viewModel: ReceiptScreenViewModel) {
    when (edit) {
        is ReceiptEdit.Item -> {
            val item = state.items.firstOrNull { it.id == edit.id }
            ReceiptEditSheet(
                title = stringResource(if (item == null) R.string.receipt_new_item else R.string.receipt_edit_item),
                initialName = item?.name.orEmpty(),
                initialCents = item?.priceCents ?: 0L,
                currency = state.currency,
                onSave = viewModel::saveEdit,
                onDismiss = viewModel::dismissEdit,
                onDelete = item?.let { { viewModel.deleteItem(it.id) } },
            )
        }
        ReceiptEdit.Extras -> ReceiptEditSheet(
            title = stringResource(R.string.receipt_edit_service),
            initialName = null,
            initialCents = state.serviceCents,
            currency = state.currency,
            onSave = viewModel::saveEdit,
            onDismiss = viewModel::dismissEdit,
        )
        ReceiptEdit.Total -> ReceiptEditSheet(
            title = stringResource(R.string.receipt_edit_total),
            initialName = null,
            initialCents = state.totalCents,
            currency = state.currency,
            onSave = viewModel::saveEdit,
            onDismiss = viewModel::dismissEdit,
        )
    }
}

@StringRes
private fun sendHint(state: ReceiptUiState): Int? = when {
    state.canSend -> null
    state.items.isEmpty() -> R.string.receipt_hint_no_items
    !state.everyItemAssigned -> R.string.receipt_hint_unassigned
    !state.addsUp || state.totalCents <= 0 -> R.string.receipt_hint_mismatch
    else -> null
}

@Composable
private fun SaveScanRow(saved: Boolean, onClick: () -> Unit) {
    Text(
        text = stringResource(if (saved) R.string.receipt_scan_saved else R.string.receipt_save_scan),
        style = CeroTheme.type.secondary,
        color = CeroTheme.colors.textSecondary,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = !saved, onClick = withHaptic(CeroHaptic.Tap, onClick))
            .padding(vertical = Spacing.sm),
    )
}

@Composable
private fun AddItemRow(onClick: () -> Unit) {
    val colors = CeroTheme.colors
    Text(
        text = "+ " + stringResource(R.string.receipt_add_item),
        style = CeroTheme.type.body,
        color = colors.accentText,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = withHaptic(CeroHaptic.Tap, onClick))
            .padding(vertical = Spacing.md),
    )
}

@Composable
private fun ReceiptWaiting(isReading: Boolean, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val colors = CeroTheme.colors
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .padding(horizontal = Spacing.screenMargin)
            .padding(top = Spacing.lg),
    ) {
        CircleIconButton(icon = R.drawable.ic_back, contentDescription = stringResource(R.string.cd_back), onClick = onBack)
        if (isReading) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.md, Alignment.CenterVertically),
            ) {
                CircularProgressIndicator(color = colors.accent)
                Text(text = stringResource(R.string.receipt_reading), style = CeroTheme.type.body, color = colors.textSecondary)
            }
        }
    }
}

@Composable
private fun ReceiptFailed(onBack: () -> Unit, onRetake: () -> Unit, onTypeItems: () -> Unit, modifier: Modifier = Modifier) {
    val colors = CeroTheme.colors
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .padding(horizontal = Spacing.screenMargin)
            .padding(top = Spacing.lg),
    ) {
        CircleIconButton(icon = R.drawable.ic_back, contentDescription = stringResource(R.string.cd_back), onClick = onBack)
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.md, Alignment.CenterVertically),
        ) {
            FailureToast(
                title = stringResource(R.string.feedback_receipt_failed),
                message = stringResource(R.string.feedback_receipt_failed_hint),
                actionLabel = stringResource(R.string.feedback_retake),
                onAction = onRetake,
            )
            TextAction(text = stringResource(R.string.receipt_type_items), onClick = onTypeItems)
        }
    }
}

@Composable
fun ReceiptContent(
    state: ReceiptUiState,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onScanAgain: () -> Unit = {},
    onToggleEater: (itemId: String, personId: String) -> Unit = { _, _ -> },
    onSelectEveryone: (itemId: String) -> Unit = {},
    onClearEaters: (itemId: String) -> Unit = {},
    onModeChange: (AssignMode) -> Unit = {},
    onSelectPerson: (personId: String) -> Unit = {},
    onOpenPicker: (itemId: String) -> Unit = {},
    onClosePicker: () -> Unit = {},
    onChooseCurrency: () -> Unit = {},
    onEditItem: (String) -> Unit = {},
    onNewItem: () -> Unit = {},
    onEditExtras: () -> Unit = {},
    onEditTotal: () -> Unit = {},
    onSaveScan: () -> Unit = {},
    onSendSplit: () -> Unit = {},
) {
    CompositionLocalProvider(LocalReceiptCurrency provides state.currency) {
        ReceiptBody(
            state = state,
            modifier = modifier,
            onBack = onBack,
            onScanAgain = onScanAgain,
            onToggleEater = onToggleEater,
            onSelectEveryone = onSelectEveryone,
            onClearEaters = onClearEaters,
            onModeChange = onModeChange,
            onSelectPerson = onSelectPerson,
            onOpenPicker = onOpenPicker,
            onClosePicker = onClosePicker,
            onChooseCurrency = onChooseCurrency,
            onEditItem = onEditItem,
            onNewItem = onNewItem,
            onEditExtras = onEditExtras,
            onEditTotal = onEditTotal,
            onSaveScan = onSaveScan,
            onSendSplit = onSendSplit,
        )
    }
}

@Composable
private fun ReceiptBody(
    state: ReceiptUiState,
    modifier: Modifier,
    onBack: () -> Unit,
    onScanAgain: () -> Unit,
    onToggleEater: (itemId: String, personId: String) -> Unit,
    onSelectEveryone: (itemId: String) -> Unit,
    onClearEaters: (itemId: String) -> Unit,
    onModeChange: (AssignMode) -> Unit,
    onSelectPerson: (personId: String) -> Unit,
    onOpenPicker: (itemId: String) -> Unit,
    onClosePicker: () -> Unit,
    onChooseCurrency: () -> Unit,
    onEditItem: (String) -> Unit,
    onNewItem: () -> Unit,
    onEditExtras: () -> Unit,
    onEditTotal: () -> Unit,
    onSaveScan: () -> Unit,
    onSendSplit: () -> Unit,
) {
    val colors = CeroTheme.colors
    val activePerson = state.activePerson
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding(),
    ) {
        Column(Modifier.padding(horizontal = Spacing.screenMargin).padding(top = Spacing.lg)) {
            ReceiptTopBar(onBack = onBack, onScanAgain = onScanAgain)
            ReceiptHeader(state = state, onChooseCurrency = onChooseCurrency, modifier = Modifier.padding(top = 22.dp, bottom = Spacing.lg))
            ModeSelector(selected = state.mode, onSelect = onModeChange)
        }
        if (state.mode == AssignMode.ByPerson && activePerson != null) {
            PersonPicker(
                people = state.people,
                activeId = activePerson.id,
                onSelect = onSelectPerson,
                modifier = Modifier.padding(top = Spacing.lg),
            )
            PersonShareLine(
                person = activePerson,
                shareCents = state.shareCents(activePerson.id),
                modifier = Modifier.padding(horizontal = Spacing.screenMargin, vertical = Spacing.md),
            )
        } else {
            Spacer(Modifier.height(Spacing.lg))
        }
        val listState = rememberLazyListState()
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = Spacing.screenMargin),
        ) {
            items(state.items, key = { it.id }) { item ->
                when {
                    state.mode == AssignMode.ByPerson && activePerson != null -> PersonModeItemRow(
                        item = item,
                        people = state.people,
                        person = activePerson,
                        onToggle = { onToggleEater(item.id, activePerson.id) },
                    )
                    state.isLargeGroup -> SummaryItemRow(
                        item = item,
                        people = state.people,
                        onOpenPicker = { onOpenPicker(item.id) },
                        onEdit = { onEditItem(item.id) },
                    )
                    else -> ChipItemRow(
                        item = item,
                        people = state.people,
                        onToggle = { personId -> onToggleEater(item.id, personId) },
                        onEdit = { onEditItem(item.id) },
                    )
                }
            }
            item(key = "add-item") {
                AddItemRow(onClick = onNewItem)
            }
            if (state.canSaveScan) {
                item(key = "save-scan") {
                    SaveScanRow(saved = state.scanSaved, onClick = onSaveScan)
                }
            }
        }
        ReceiptSummary(
            serviceCents = state.serviceCents,
            totalCents = state.totalCents,
            showEdge = listState.canScrollForward,
            onEditService = onEditExtras,
            onEditTotal = onEditTotal,
        )
        sendHint(state)?.let { hint ->
            Text(
                text = stringResource(hint),
                style = CeroTheme.type.secondary,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.screenMargin)
                    .padding(top = Spacing.sm),
            )
        }
        PrimaryButton(
            text = stringResource(R.string.receipt_send_split, state.groupName),
            onClick = onSendSplit,
            enabled = state.canSend,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.bottomBarMargin)
                .padding(top = Spacing.sm, bottom = Spacing.lg),
        )
    }

    val pickerItem = state.pickerItem
    if (pickerItem != null) {
        PeoplePickerSheet(
            item = pickerItem,
            people = state.people,
            onToggle = { personId -> onToggleEater(pickerItem.id, personId) },
            onSelectEveryone = { onSelectEveryone(pickerItem.id) },
            onClear = { onClearEaters(pickerItem.id) },
            onDismiss = onClosePicker,
        )
    }
}

@Composable
private fun ReceiptTopBar(onBack: () -> Unit, onScanAgain: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        CircleIconButton(
            icon = R.drawable.ic_back,
            contentDescription = stringResource(R.string.cd_back),
            onClick = onBack,
        )
        CaptionText(stringResource(R.string.receipt_title))
        CircleIconButton(
            icon = R.drawable.ic_receipt_scan,
            contentDescription = stringResource(R.string.receipt_cd_scan_again),
            onClick = onScanAgain,
        )
    }
}

@Composable
private fun ReceiptHeader(state: ReceiptUiState, onChooseCurrency: () -> Unit, modifier: Modifier = Modifier) {
    val colors = CeroTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier.weight(1f, fill = false),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = state.merchant.ifBlank { stringResource(R.string.receipt_untitled) },
                style = CeroTheme.type.title.copy(lineHeight = 28.sp),
                color = colors.textPrimary,
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = pluralStringResource(R.plurals.receipt_items_found, state.items.size, state.items.size),
                    style = CeroTheme.type.secondary,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                val currencyLabel = stringResource(R.string.receipt_cd_currency, state.currency)
                Text(
                    text = state.currency,
                    style = CeroTheme.type.secondary,
                    color = colors.textPrimary,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .clip(CircleShape)
                        .border(1.dp, colors.borderStrong, CircleShape)
                        .clickable(onClick = withHaptic(CeroHaptic.Tap, onChooseCurrency))
                        .semantics { contentDescription = currencyLabel }
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                )
            }
        }
        TallyChip(addsUp = state.addsUp, differenceCents = state.differenceCents)
    }
}

@Composable
private fun TallyChip(addsUp: Boolean, differenceCents: Long) {
    val colors = CeroTheme.colors
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .border(1.dp, colors.border, CircleShape)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (addsUp) {
            CeroIcon(icon = R.drawable.ic_check, size = 12.dp, tint = colors.accentText)
        }
        Text(
            text = if (addsUp) {
                stringResource(R.string.receipt_adds_up)
            } else {
                stringResource(R.string.receipt_off_by, formatCents(abs(differenceCents), LocalReceiptCurrency.current))
            },
            style = CeroTheme.type.caption.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Medium),
            color = colors.textPrimary,
        )
    }
}

@Composable
private fun ModeSelector(selected: AssignMode, onSelect: (AssignMode) -> Unit) {
    val colors = CeroTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(colors.surface)
            .border(1.dp, colors.hairline, CircleShape)
            .padding(3.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        AssignMode.entries.forEach { mode ->
            val isSelected = mode == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) colors.textPrimary else colors.surface)
                    .selectable(selected = isSelected, role = Role.Tab, onClick = withHaptic(CeroHaptic.Select) { onSelect(mode) }),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(
                        if (mode == AssignMode.ByItem) R.string.receipt_mode_by_item else R.string.receipt_mode_by_person,
                    ),
                    style = CeroTheme.type.secondary.copy(
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    color = if (isSelected) colors.background else colors.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun ItemHeadline(item: ReceiptItem, modifier: Modifier = Modifier, onEdit: (() -> Unit)? = null) {
    val colors = CeroTheme.colors
    val editLabel = stringResource(R.string.receipt_cd_edit_item, item.name)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onEdit != null) {
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = withHaptic(CeroHaptic.Tap, onEdit))
                        .semantics { contentDescription = editLabel }
                } else {
                    Modifier
                }
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = item.name,
            style = CeroTheme.type.body,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = formatCents(item.priceCents, LocalReceiptCurrency.current),
            style = CeroTheme.type.rowAmount.copy(fontSize = 16.sp),
            color = colors.textPrimary,
            textAlign = TextAlign.End,
        )
    }
}

@Composable
private fun ItemDivider() {
    HorizontalDivider(thickness = Sizes.hairline, color = CeroTheme.colors.hairline)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipItemRow(item: ReceiptItem, people: List<ReceiptPerson>, onToggle: (String) -> Unit, onEdit: () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        ItemDivider()
        Column(
            modifier = Modifier.padding(vertical = Spacing.md),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ItemHeadline(item, onEdit = onEdit)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                people.forEach { person ->
                    NameChip(
                        person = person,
                        selected = person.id in item.eaterIds,
                        onToggle = { onToggle(person.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun NameChip(person: ReceiptPerson, selected: Boolean, onToggle: () -> Unit) {
    val haptic = rememberHaptic()
    val colors = CeroTheme.colors
    Row(
        modifier = Modifier
            .height(34.dp)
            .clip(CircleShape)
            .then(
                if (selected) {
                    Modifier.background(colors.accent)
                } else {
                    Modifier.border(1.dp, colors.borderStrong, CircleShape)
                },
            )
            .toggleable(value = selected, role = Role.Checkbox, onValueChange = { checked -> haptic(if (checked) CeroHaptic.ToggleOn else CeroHaptic.ToggleOff); onToggle() })
            .padding(start = 4.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Avatar(
            animal = person.avatar,
            size = 26.dp,
            modifier = Modifier.alpha(if (selected) 1f else 0.45f),
        )
        Text(
            text = person.displayName(),
            style = CeroTheme.type.secondary.copy(fontWeight = FontWeight.Medium),
            color = if (selected) colors.onAccent else colors.textSecondary,
        )
        if (selected) {
            CeroIcon(icon = R.drawable.ic_check, size = 12.dp, tint = colors.onAccent)
        }
    }
}

@Composable
private fun SummaryItemRow(item: ReceiptItem, people: List<ReceiptPerson>, onOpenPicker: () -> Unit, onEdit: () -> Unit) {
    val colors = CeroTheme.colors
    val description = stringResource(R.string.receipt_cd_choose_people, item.name)
    Column(Modifier.fillMaxWidth()) {
        ItemDivider()
        Column(
            modifier = Modifier.padding(vertical = Spacing.md),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ItemHeadline(item, onEdit = onEdit)
            Row(
                modifier = Modifier
                    .heightIn(min = 38.dp)
                    .clip(CircleShape)
                    .border(1.dp, colors.border, CircleShape)
                    .clickable(onClickLabel = description, onClick = withHaptic(CeroHaptic.Tap, onOpenPicker))
                    .padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val eaters = people.filter { it.id in item.eaterIds }
                if (eaters.isNotEmpty()) {
                    AvatarStack(animals = eaters.take(3).map { it.avatar }, size = 26.dp, overlap = 8.dp)
                }
                Text(
                    text = eaterSummary(eaters, people),
                    style = CeroTheme.type.secondary.copy(fontWeight = FontWeight.Medium),
                    color = if (eaters.isEmpty()) colors.accentText else colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = if (eaters.isEmpty()) 8.dp else 0.dp),
                )
                CeroIcon(icon = R.drawable.ic_chevron_right, size = 14.dp, tint = colors.textSecondary)
            }
        }
    }
}

@Composable
private fun eaterSummary(eaters: List<ReceiptPerson>, people: List<ReceiptPerson>): String {
    val missing = people.filter { it !in eaters }
    return when {
        eaters.isEmpty() -> stringResource(R.string.receipt_nobody)
        missing.isEmpty() -> stringResource(R.string.receipt_everyone)
        missing.size == 1 && people.size > 2 -> stringResource(R.string.receipt_everyone_except, missing[0].displayName())
        eaters.size == 1 -> stringResource(R.string.receipt_names_one, eaters[0].displayName())
        eaters.size == 2 -> stringResource(R.string.receipt_names_two, eaters[0].displayName(), eaters[1].displayName())
        else -> stringResource(R.string.receipt_names_more, eaters[0].displayName(), eaters[1].displayName(), eaters.size - 2)
    }
}

@Composable
private fun PersonPicker(
    people: List<ReceiptPerson>,
    activeId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CeroTheme.colors
    LazyRow(
        modifier = modifier.selectableGroup(),
        contentPadding = PaddingValues(horizontal = Spacing.screenMargin),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        items(people, key = { it.id }) { person ->
            val selected = person.id == activeId
            Row(
                modifier = Modifier
                    .height(38.dp)
                    .clip(CircleShape)
                    .then(
                        if (selected) {
                            Modifier.background(colors.textPrimary)
                        } else {
                            Modifier.border(1.dp, colors.border, CircleShape)
                        },
                    )
                    .selectable(selected = selected, role = Role.RadioButton, onClick = withHaptic(CeroHaptic.Select) { onSelect(person.id) })
                    .padding(start = 4.dp, end = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Avatar(animal = person.avatar, size = 30.dp)
                Text(
                    text = person.displayName(),
                    style = CeroTheme.type.bodySmall.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium),
                    color = if (selected) colors.background else colors.textPrimary,
                )
            }
        }
    }
}

@Composable
private fun PersonShareLine(person: ReceiptPerson, shareCents: Long, modifier: Modifier = Modifier) {
    val colors = CeroTheme.colors
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = stringResource(R.string.receipt_tap_what_they_had, person.displayName()),
            style = CeroTheme.type.bodySmall,
            color = colors.textPrimary,
        )
        Text(
            text = stringResource(R.string.receipt_share_so_far, formatCents(shareCents, LocalReceiptCurrency.current)),
            style = CeroTheme.type.secondary,
            color = colors.textSecondary,
        )
    }
}

@Composable
private fun PersonModeItemRow(
    item: ReceiptItem,
    people: List<ReceiptPerson>,
    person: ReceiptPerson,
    onToggle: () -> Unit,
) {
    val haptic = rememberHaptic()
    val colors = CeroTheme.colors
    val selected = person.id in item.eaterIds
    val eaters = people.filter { it.id in item.eaterIds }
    ListRow(
        height = 64.dp,
        modifier = Modifier.toggleable(value = selected, role = Role.Checkbox, onValueChange = { checked -> haptic(if (checked) CeroHaptic.ToggleOn else CeroHaptic.ToggleOff); onToggle() }),
        leading = { CheckMark(selected) },
        trailing = {
            Text(
                text = formatCents(item.priceCents, LocalReceiptCurrency.current),
                style = CeroTheme.type.rowAmount.copy(fontSize = 16.sp),
                color = if (selected) colors.textPrimary else colors.textSecondary,
            )
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = item.name,
                style = CeroTheme.type.body,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = eaterSummary(eaters, people),
                style = CeroTheme.type.secondary,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CheckMark(selected: Boolean) {
    val colors = CeroTheme.colors
    if (selected) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(colors.accent),
            contentAlignment = Alignment.Center,
        ) {
            CeroIcon(icon = R.drawable.ic_check, size = 14.dp, tint = colors.onAccent)
        }
    } else {
        Box(
            modifier = Modifier
                .size(24.dp)
                .border(1.5.dp, colors.borderStrong, CircleShape),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PeoplePickerSheet(
    item: ReceiptItem,
    people: List<ReceiptPerson>,
    onToggle: (String) -> Unit,
    onSelectEveryone: () -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = CeroTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.background,
        contentColor = colors.textPrimary,
    ) {
        PeoplePickerContent(
            item = item,
            people = people,
            onToggle = onToggle,
            onSelectEveryone = onSelectEveryone,
            onClear = onClear,
            onDone = onDismiss,
            modifier = Modifier.navigationBarsPadding(),
        )
    }
}

@Composable
private fun PeoplePickerContent(
    item: ReceiptItem,
    people: List<ReceiptPerson>,
    onToggle: (String) -> Unit,
    onSelectEveryone: () -> Unit,
    onClear: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = rememberHaptic()
    val colors = CeroTheme.colors
    var query by rememberSaveable { mutableStateOf("") }
    val term = query.removePrefix("@").trim()
    val filtered = if (term.isEmpty()) {
        people
    } else {
        people.filter { it.name.contains(term, ignoreCase = true) || it.username.contains(term, ignoreCase = true) }
    }
    Column(modifier = modifier.padding(horizontal = Spacing.screenMargin)) {
        CaptionText(stringResource(R.string.receipt_who_had))
        ItemHeadline(item, modifier = Modifier.padding(top = Spacing.sm))
        SearchField(
            value = query,
            onValueChange = { query = it },
            placeholder = stringResource(R.string.receipt_search_people),
            modifier = Modifier.padding(top = Spacing.lg),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = Spacing.md, bottom = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.receipt_picker_count, item.eaterIds.size, people.size),
                style = CeroTheme.type.secondary,
                color = colors.textSecondary,
                modifier = Modifier.weight(1f),
            )
            TextAction(stringResource(R.string.receipt_select_everyone), onSelectEveryone)
            TextAction(stringResource(R.string.receipt_clear), onClear)
        }
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
        ) {
            filtered.forEach { person ->
                val selected = person.id in item.eaterIds
                ListRow(
                    modifier = Modifier.toggleable(
                        value = selected,
                        role = Role.Checkbox,
                        onValueChange = { checked -> haptic(if (checked) CeroHaptic.ToggleOn else CeroHaptic.ToggleOff); onToggle(person.id) },
                    ),
                    leading = { Avatar(animal = person.avatar, size = Sizes.avatarPicker) },
                    trailing = { CheckMark(selected) },
                ) {
                    TitleSubtitle(
                        title = person.displayName(),
                        subtitle = stringResource(R.string.username_handle, person.username),
                    )
                }
            }
            if (filtered.isEmpty()) {
                Text(
                    text = stringResource(R.string.receipt_no_matches, query),
                    style = CeroTheme.type.secondary,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(vertical = Spacing.xxl),
                )
            }
        }
        PrimaryButton(
            text = stringResource(R.string.receipt_done),
            onClick = onDone,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = Spacing.md, bottom = Spacing.lg),
        )
    }
}

@Composable
private fun TextAction(text: String, onClick: () -> Unit) {
    Text(
        text = text,
        style = CeroTheme.type.secondary.copy(fontWeight = FontWeight.SemiBold),
        color = CeroTheme.colors.accentText,
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = withHaptic(CeroHaptic.Tap, onClick))
            .padding(horizontal = 10.dp, vertical = 8.dp),
    )
}

@Composable
private fun ReceiptPerson.displayName(): String =
    if (isYou) stringResource(R.string.receipt_you) else name

@Composable
private fun ReceiptSummary(
    serviceCents: Long,
    totalCents: Long,
    showEdge: Boolean,
    onEditService: () -> Unit,
    onEditTotal: () -> Unit,
) {
    val colors = CeroTheme.colors
    val edgeAlpha by animateFloatAsState(if (showEdge) 1f else 0f, label = "summaryEdge")
    Box(Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.background)
                .padding(horizontal = Spacing.screenMargin),
        ) {
            ServiceRow(serviceCents = serviceCents, onClick = onEditService)
            TotalRow(totalCents = totalCents, onClick = onEditTotal)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(Spacing.xxl)
                .offset(y = -Spacing.xxl)
                .alpha(edgeAlpha)
                .background(Brush.verticalGradient(listOf(Color.Transparent, colors.background))),
        )
    }
}

@Composable
private fun ServiceRow(serviceCents: Long, onClick: () -> Unit) {
    val colors = CeroTheme.colors
    Column(Modifier.fillMaxWidth().clickable(onClick = withHaptic(CeroHaptic.Tap, onClick))) {
        HorizontalDivider(thickness = Sizes.hairline, color = colors.hairline)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp - Sizes.hairline),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.receipt_service_shared),
                style = CeroTheme.type.secondary,
                color = colors.textSecondary,
            )
            Text(text = formatCents(serviceCents, LocalReceiptCurrency.current), style = CeroTheme.type.secondary, color = colors.textSecondary)
        }
    }
}

@Composable
private fun TotalRow(totalCents: Long, onClick: () -> Unit) {
    val colors = CeroTheme.colors
    Column(Modifier.fillMaxWidth().clickable(onClick = withHaptic(CeroHaptic.Tap, onClick))) {
        HorizontalDivider(thickness = Sizes.hairline, color = colors.borderStrong)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            CaptionText(stringResource(R.string.receipt_total), modifier = Modifier.padding(bottom = 4.dp))
            Text(
                text = formatCents(totalCents, LocalReceiptCurrency.current),
                style = CeroTheme.type.rowAmount.copy(fontSize = 24.sp, lineHeight = 28.sp),
                color = colors.textPrimary,
            )
        }
    }
}

@Preview(name = "Small group, name chips", showBackground = true, backgroundColor = 0xFF1A1B1A, widthDp = 390, heightDp = 844)
@Composable
private fun ReceiptSmallGroupPreview() {
    CeroTheme(darkTheme = true) { ReceiptContent(state = SampleReceiptUiState) }
}

@Preview(name = "Small group, light", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun ReceiptSmallGroupLightPreview() {
    CeroTheme(darkTheme = false) { ReceiptContent(state = SampleReceiptUiState) }
}

@Preview(name = "Large group, summaries", showBackground = true, backgroundColor = 0xFF1A1B1A, widthDp = 390, heightDp = 844)
@Composable
private fun ReceiptLargeGroupPreview() {
    CeroTheme(darkTheme = true) { ReceiptContent(state = SampleLargeReceiptUiState) }
}

@Preview(name = "Large group, by person", showBackground = true, backgroundColor = 0xFF1A1B1A, widthDp = 390, heightDp = 844)
@Composable
private fun ReceiptByPersonPreview() {
    CeroTheme(darkTheme = true) {
        ReceiptContent(
            state = SampleLargeReceiptUiState.copy(mode = AssignMode.ByPerson, activePersonId = "ama"),
        )
    }
}

@Preview(name = "People picker sheet", showBackground = true, backgroundColor = 0xFF1A1B1A, widthDp = 390, heightDp = 760)
@Composable
private fun ReceiptPickerPreview() {
    CeroTheme(darkTheme = true) {
        Box(Modifier.background(CeroTheme.colors.background).padding(top = Spacing.lg)) {
            PeoplePickerContent(
                item = SampleLargeReceiptUiState.items[1],
                people = SampleLargeReceiptUiState.people,
                onToggle = {},
                onSelectEveryone = {},
                onClear = {},
                onDone = {},
            )
        }
    }
}
