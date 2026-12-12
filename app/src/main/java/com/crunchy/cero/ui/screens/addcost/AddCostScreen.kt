package com.crunchy.cero.ui.screens.addcost

import com.crunchy.cero.ui.components.SegmentedPills
import com.crunchy.cero.ui.components.SelectionMark
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import com.crunchy.cero.ui.components.RollingText
import com.crunchy.cero.ui.components.pressScale
import com.crunchy.cero.ui.components.riseIn
import kotlinx.coroutines.delay
import com.crunchy.cero.ui.components.CeroHaptic
import com.crunchy.cero.ui.components.withHaptic
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.animation.Crossfade
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.crunchy.cero.R
import com.crunchy.cero.ui.components.Avatar
import com.crunchy.cero.ui.components.CaptionText
import com.crunchy.cero.ui.components.CeroIcon
import com.crunchy.cero.ui.components.CircleIconButton
import com.crunchy.cero.ui.category.ExpenseCategory
import com.crunchy.cero.ui.components.CategoryTile
import com.crunchy.cero.ui.components.CategoryPickerSheet
import com.crunchy.cero.ui.components.CurrencyPickerSheet
import com.crunchy.cero.ui.components.FieldErrorText
import com.crunchy.cero.ui.components.ListRow
import com.crunchy.cero.ui.components.PrimaryButton
import com.crunchy.cero.ui.components.TitleSubtitle
import com.crunchy.cero.ui.components.currencySymbol
import com.crunchy.cero.ui.components.formatCents
import com.crunchy.cero.ui.components.formatRate
import com.crunchy.cero.ui.theme.CeroTheme
import com.crunchy.cero.ui.theme.Sizes
import com.crunchy.cero.ui.theme.Spacing

@Composable
fun AddCostScreen(
    groupId: String?,
    expenseId: String? = null,
    modifier: Modifier = Modifier,
    viewModel: AddCostScreenViewModel = hiltViewModel<AddCostScreenViewModel, AddCostScreenViewModel.Factory>(
        creationCallback = { factory -> factory.create(groupId, expenseId) },
    ),
    onClose: () -> Unit = {},
    onScanReceipt: (String) -> Unit = {},
    onAddCost: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    AddCostContent(
        state = state,
        modifier = modifier,
        onClose = onClose,
        onChooseGroup = viewModel::openGroupPicker,
        onAmountDigitsChange = viewModel::onAmountDigitsChange,
        onDescriptionChange = viewModel::onDescriptionChange,
        onChooseCategory = viewModel::openCategoryPicker,
        onScanReceipt = { state.groupId?.let(onScanReceipt) ?: viewModel.openGroupPicker() },
        onSelectPayer = viewModel::selectPayer,
        onSelectSplitMode = viewModel::selectSplitMode,
        onToggleMember = viewModel::toggleMember,
        onExactShareChange = viewModel::setExactShare,
        onShareFocused = viewModel::onShareFocused,
        onChooseCurrency = viewModel::openCurrencyPicker,
        onEditRate = viewModel::editRate,
        onRateChange = viewModel::onRateChange,
        onUseMarketRate = viewModel::useMarketRate,
        onAddCost = { viewModel.save(onSaved = onAddCost) },
    )
    if (state.isPickingCurrency) {
        CurrencyPickerSheet(
            selected = state.currency,
            onSelect = viewModel::selectCurrency,
            onDismiss = viewModel::closeCurrencyPicker,
        )
    }
    if (state.isPickingCategory) {
        CategoryPickerSheet(
            selected = state.category,
            onSelect = viewModel::selectCategory,
            onDismiss = viewModel::closeCategoryPicker,
        )
    }
    if (state.isPickingGroup) {
        GroupPickerSheet(
            options = state.groupOptions,
            selectedGroupId = state.groupId,
            onSelect = viewModel::selectGroup,
            onDismiss = viewModel::closeGroupPicker,
        )
    }
}

@Composable
fun AddCostContent(
    state: AddCostUiState,
    modifier: Modifier = Modifier,
    onClose: () -> Unit = {},
    onChooseGroup: () -> Unit = {},
    onAmountDigitsChange: (String) -> Unit = {},
    onDescriptionChange: (String) -> Unit = {},
    onChooseCategory: () -> Unit = {},
    onScanReceipt: () -> Unit = {},
    onSelectPayer: (String) -> Unit = {},
    onSelectSplitMode: (SplitMode) -> Unit = {},
    onToggleMember: (String) -> Unit = {},
    onExactShareChange: (String, String) -> Unit = { _, _ -> },
    onShareFocused: () -> Unit = {},
    onChooseCurrency: () -> Unit = {},
    onEditRate: () -> Unit = {},
    onRateChange: (String) -> Unit = {},
    onUseMarketRate: () -> Unit = {},
    onAddCost: () -> Unit = {},
) {
    val colors = CeroTheme.colors
    val shares = state.sharesCents
    var introPlayed by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(ADD_COST_INTRO_MILLIS)
        introPlayed = true
    }
    val animateIn = remember { !introPlayed }
    var section = 0
    @Composable
    fun Modifier.entrance(): Modifier = riseIn(delayMillis = 60L + section++ * 45L, enabled = animateIn)
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding(),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.screenMargin)
                .padding(top = Spacing.lg),
        ) {
            AddCostTopBar(groupName = state.groupName, onClose = onClose, onChooseGroup = onChooseGroup)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 30.dp)
                    .entrance(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AmountField(cents = state.amountCents, currency = state.currency, onDigitsChange = onAmountDigitsChange)
                CurrencyChip(currency = state.currency, onClick = onChooseCurrency)
                AnimatedVisibility(
                    visible = state.isConverted,
                    enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                    exit = shrinkVertically(tween(200)) + fadeOut(tween(150)),
                ) {
                    ConversionSection(
                        state = state,
                        onEditRate = onEditRate,
                        onRateChange = onRateChange,
                        onUseMarketRate = onUseMarketRate,
                    )
                }
                DescriptionField(
                    value = state.description,
                    category = state.category,
                    onValueChange = onDescriptionChange,
                    onCategoryClick = onChooseCategory,
                )
            }
            ScanReceiptButton(
                onClick = onScanReceipt,
                modifier = Modifier
                    .padding(top = 22.dp)
                    .align(Alignment.CenterHorizontally)
                    .entrance(),
            )
            PaidByRow(
                state = state,
                onSelectPayer = onSelectPayer,
                modifier = Modifier
                    .padding(top = 30.dp)
                    .entrance(),
            )
            SplitRow(selected = state.splitMode, onSelect = onSelectSplitMode, modifier = Modifier.entrance())
            AnimatedVisibility(
                visible = state.splitMode == SplitMode.Exact && state.amountCents > 0,
                enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                exit = shrinkVertically(tween(200)) + fadeOut(tween(150)),
            ) {
                RemainingHint(remainingCents = state.remainingCents, currency = state.currency)
            }
            state.members.forEach { member ->
                val included = member.id in state.includedIds
                MemberRow(
                    modifier = Modifier.entrance(),
                    member = member,
                    isPayer = member.id == state.payerId,
                    included = included,
                    shareCents = shares[member.id],
                    currency = state.currency,
                    editable = state.splitMode == SplitMode.Exact,
                    requestFocus = member.id == state.focusMemberId,
                    onFocused = onShareFocused,
                    onShareChange = { digits -> onExactShareChange(member.id, digits) },
                    onClick = { onToggleMember(member.id) },
                )
            }
        }
        var lastError by remember { mutableStateOf(state.errorRes) }
        if (state.errorRes != null) lastError = state.errorRes
        AnimatedVisibility(
            visible = state.errorRes != null,
            enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
            exit = shrinkVertically(tween(200)) + fadeOut(tween(150)),
        ) {
            lastError?.let { error ->
                FieldErrorText(
                    message = stringResource(error),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = Spacing.sm),
                )
            }
        }
        PrimaryButton(
            text = addButtonText(state),
            onClick = onAddCost,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.bottomBarMargin)
                .padding(top = Spacing.sm, bottom = Spacing.lg),
        )
    }
}

@Composable
private fun AddCostTopBar(groupName: String, onClose: () -> Unit, onChooseGroup: () -> Unit) {
    val colors = CeroTheme.colors
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            CircleIconButton(
                icon = R.drawable.ic_close,
                contentDescription = stringResource(R.string.cd_close),
                onClick = onClose,
            )
            val groupLabel = stringResource(R.string.addcost_cd_choose_group, groupName)
            Row(
                modifier = Modifier
                    .height(Sizes.iconButton)
                    .clip(CircleShape)
                    .border(1.dp, colors.border, CircleShape)
                    .clickable(onClickLabel = groupLabel, role = Role.Button, onClick = withHaptic(CeroHaptic.Tap, onChooseGroup))
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = groupName,
                    style = CeroTheme.type.secondary.copy(fontWeight = FontWeight.Medium),
                    color = colors.textPrimary,
                )
                CeroIcon(icon = R.drawable.ic_addcost_chevron_down, size = 14.dp)
            }
        }
        CaptionText(stringResource(R.string.addcost_title))
    }
}

@Composable
private fun AmountField(cents: Long, currency: String, onDigitsChange: (String) -> Unit) {
    val colors = CeroTheme.colors
    val type = CeroTheme.type
    val previous = remember { mutableLongStateOf(cents) }
    val rollUp = cents >= previous.longValue
    SideEffect { previous.longValue = cents }
    val affixStyle = type.displayAmount.copy(fontSize = 26.sp, lineHeight = 68.sp, letterSpacing = 0.sp)
    val wholeStyle = type.displayAmount.copy(fontSize = 68.sp, lineHeight = 68.sp)
    val wholeColor by animateColorAsState(if (cents == 0L) colors.textMuted else colors.textPrimary, label = "amountColor")
    val bump = remember { Animatable(1f) }
    LaunchedEffect(cents) {
        if (cents != 0L) {
            bump.snapTo(1.035f)
            bump.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium))
        }
    }
    val symbol = currencySymbol(currency)
    val centsSuffix = stringResource(R.string.addcost_cents_suffix, (cents % 100).toInt())
    val amountLabel = stringResource(R.string.addcost_cd_amount, formatCents(cents, currency))
    BasicTextField(
        value = if (cents == 0L) "" else cents.toString(),
        onValueChange = onDigitsChange,
        singleLine = true,
        cursorBrush = SolidColor(colors.accent),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        textStyle = type.body.copy(color = colors.textPrimary),
        modifier = Modifier.semantics { contentDescription = amountLabel },
        decorationBox = { innerTextField ->
            Box(contentAlignment = Alignment.Center) {
                Row(
                    modifier = Modifier.graphicsLayer {
                        scaleX = bump.value
                        scaleY = bump.value
                    },
                ) {
                    Text(text = symbol, style = affixStyle, color = colors.textSecondary, modifier = Modifier.alignByBaseline())
                    RollingText(
                        text = (cents / 100).toString(),
                        style = wholeStyle,
                        color = wholeColor,
                        rollUp = rollUp,
                        modifier = Modifier.alignByBaseline(),
                    )
                    RollingText(
                        text = centsSuffix,
                        style = affixStyle,
                        color = colors.textSecondary,
                        rollUp = rollUp,
                        modifier = Modifier.alignByBaseline(),
                    )
                }
                Box(
                    Modifier
                        .matchParentSize()
                        .alpha(0f),
                ) { innerTextField() }
            }
        },
    )
}

@Composable
private fun DescriptionField(
    value: String,
    category: ExpenseCategory,
    onValueChange: (String) -> Unit,
    onCategoryClick: () -> Unit,
) {
    val colors = CeroTheme.colors
    val textStyle = CeroTheme.type.body.copy(fontWeight = FontWeight.Normal, textAlign = TextAlign.Center)
    val categoryDescription = stringResource(R.string.category_cd_chip, stringResource(category.label))
    Column(
        modifier = Modifier.width(IntrinsicSize.Max),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.padding(bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
        Crossfade(
            targetState = category,
            label = "category",
            modifier = Modifier
                .clip(RoundedCornerShape(9.dp))
                .clickable(onClick = withHaptic(CeroHaptic.Tap, onCategoryClick))
                .semantics { contentDescription = categoryDescription },
        ) { shown ->
            CategoryTile(category = shown, size = 28.dp)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            cursorBrush = SolidColor(colors.accent),
            textStyle = textStyle.copy(color = colors.textPrimary),
            modifier = Modifier.width(IntrinsicSize.Max),
            decorationBox = { innerTextField ->
                Box(contentAlignment = Alignment.Center) {
                    if (value.isEmpty()) {
                        Text(
                            text = stringResource(R.string.addcost_description_placeholder),
                            style = textStyle,
                            color = colors.textMuted,
                        )
                    }
                    innerTextField()
                }
            },
        )
        Spacer(Modifier.size(28.dp))
        }
        HorizontalDivider(thickness = Sizes.hairline, color = colors.borderStrong)
    }
}

@Composable
private fun ScanReceiptButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = CeroTheme.colors
    val source = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .pressScale(source, 0.96f)
            .height(48.dp)
            .clip(CircleShape)
            .background(colors.surface)
            .border(1.dp, colors.borderStrong, CircleShape)
            .clickable(
                interactionSource = source,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = withHaptic(CeroHaptic.Tap, onClick),
            )
            .padding(horizontal = Spacing.xl),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        CeroIcon(icon = R.drawable.ic_addcost_scan, size = 20.dp, tint = colors.accentText)
        Text(
            text = stringResource(R.string.addcost_scan_receipt),
            style = CeroTheme.type.bodySmall.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium),
            color = colors.textPrimary,
        )
    }
}

@Composable
private fun PaidByRow(
    state: AddCostUiState,
    onSelectPayer: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CeroTheme.colors
    var expanded by remember { mutableStateOf(false) }
    Column(modifier.fillMaxWidth()) {
        HorizontalDivider(thickness = Sizes.hairline, color = colors.hairline)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp - Sizes.hairline),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            CaptionText(stringResource(R.string.addcost_paid_by))
            Box {
                PayerChip(
                    member = state.payer,
                    expanded = expanded,
                    onClick = { expanded = true },
                )
                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                    offset = DpOffset(0.dp, Spacing.sm),
                    shape = PayerMenuShape,
                    containerColor = colors.raisedSurface,
                    border = BorderStroke(1.dp, colors.border),
                    shadowElevation = 16.dp,
                    tonalElevation = 0.dp,
                    modifier = Modifier.widthIn(min = 240.dp),
                ) {
                    state.members.forEach { member ->
                        PayerMenuItem(
                            member = member,
                            selected = member.id == state.payerId,
                            onClick = {
                                expanded = false
                                onSelectPayer(member.id)
                            },
                        )
                    }
                }
            }
        }
    }
}

private val PayerMenuShape = RoundedCornerShape(20.dp)

@Composable
private fun PayerChip(member: CostMember?, expanded: Boolean, onClick: () -> Unit) {
    val colors = CeroTheme.colors
    val name = member?.let { memberName(it) }.orEmpty()
    val description = stringResource(R.string.addcost_cd_paid_by, name)
    val rotation by animateFloatAsState(if (expanded) 180f else 0f, label = "chevron")
    Row(
        modifier = Modifier
            .height(40.dp)
            .clip(CircleShape)
            .background(colors.surface)
            .border(1.dp, colors.hairline, CircleShape)
            .clickable(role = Role.DropdownList, onClick = withHaptic(CeroHaptic.Tap, onClick))
            .semantics(mergeDescendants = true) { contentDescription = description }
            .padding(start = 5.dp, end = Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        if (member != null) {
            Avatar(animal = member.avatar, size = 30.dp)
        }
        Text(
            text = name,
            style = CeroTheme.type.body.copy(fontWeight = FontWeight.Medium),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 140.dp),
        )
        CeroIcon(
            icon = R.drawable.ic_addcost_chevron_down,
            size = 14.dp,
            tint = colors.textSecondary,
            modifier = Modifier.rotate(rotation),
        )
    }
}

@Composable
private fun PayerMenuItem(member: CostMember, selected: Boolean, onClick: () -> Unit) {
    val colors = CeroTheme.colors
    Row(
        modifier = Modifier
            .padding(horizontal = 6.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) colors.surface else Color.Transparent)
            .selectable(selected = selected, role = Role.RadioButton, onClick = withHaptic(CeroHaptic.Select, onClick))
            .padding(horizontal = 10.dp, vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        Avatar(animal = member.avatar, size = 36.dp)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = memberName(member),
                style = CeroTheme.type.body.copy(fontWeight = FontWeight.Medium),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (member.username.isNotBlank()) {
                Text(
                    text = stringResource(R.string.addcost_handle, member.username),
                    style = CeroTheme.type.secondary.copy(fontSize = 12.sp),
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (selected) {
            CeroIcon(icon = R.drawable.ic_check, size = 18.dp, tint = colors.accentText)
        }
    }
}

@Composable
private fun SplitRow(selected: SplitMode, onSelect: (SplitMode) -> Unit, modifier: Modifier = Modifier) {
    val colors = CeroTheme.colors
    Column(modifier.fillMaxWidth()) {
        HorizontalDivider(thickness = Sizes.hairline, color = colors.hairline)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp - Sizes.hairline),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            CaptionText(stringResource(R.string.addcost_split))
            SegmentedPills(
                options = SplitMode.entries,
                selected = selected,
                onSelect = onSelect,
                label = { stringResource(splitLabel(it)) },
                outerPadding = Spacing.xs,
                spacing = Spacing.xs,
            )
        }
    }
}

private fun splitLabel(mode: SplitMode): Int = when (mode) {
    SplitMode.Equally -> R.string.addcost_split_equally
    SplitMode.ByItem -> R.string.addcost_split_by_item
    SplitMode.Exact -> R.string.addcost_split_exact
}

@Composable
private fun MemberRow(
    member: CostMember,
    modifier: Modifier = Modifier,
    isPayer: Boolean,
    included: Boolean,
    shareCents: Long?,
    currency: String,
    editable: Boolean = false,
    requestFocus: Boolean = false,
    onFocused: () -> Unit = {},
    onShareChange: (String) -> Unit = {},
    onClick: () -> Unit,
) {
    val colors = CeroTheme.colors
    val handle = if (isPayer) {
        stringResource(R.string.addcost_handle_paid, member.username)
    } else {
        stringResource(R.string.username_handle, member.username)
    }
    val previousShare = remember { mutableLongStateOf(shareCents ?: 0L) }
    val shareUp = (shareCents ?: 0L) >= previousShare.longValue
    SideEffect { previousShare.longValue = shareCents ?: 0L }
    ListRow(
        height = 58.dp,
        onClick = onClick,
        modifier = modifier,
        leading = { Avatar(animal = member.avatar, size = Sizes.avatarList) },
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                AnimatedVisibility(
                    visible = included && shareCents != null,
                    enter = fadeIn(tween(180)) + expandHorizontally(expandFrom = Alignment.End),
                    exit = fadeOut(tween(120)) + shrinkHorizontally(shrinkTowards = Alignment.End),
                ) {
                    val cents = shareCents ?: 0L
                    if (editable) {
                        ShareField(
                            cents = cents,
                            currency = currency,
                            requestFocus = requestFocus,
                            onFocused = onFocused,
                            label = stringResource(R.string.addcost_cd_share, memberName(member), formatCents(cents, currency)),
                            onDigitsChange = onShareChange,
                        )
                    } else {
                        RollingText(
                            text = formatCents(cents, currency),
                            style = CeroTheme.type.rowAmount.copy(fontSize = 17.sp),
                            color = colors.textPrimary,
                            rollUp = shareUp,
                        )
                    }
                }
                SelectionMark(included)
            }
        },
    ) {
        TitleSubtitle(title = memberName(member), subtitle = handle)
    }
}

@Composable
private fun ShareField(
    cents: Long,
    currency: String,
    label: String,
    onDigitsChange: (String) -> Unit,
    requestFocus: Boolean = false,
    onFocused: () -> Unit = {},
) {
    val colors = CeroTheme.colors
    val focusRequester = remember { FocusRequester() }
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    LaunchedEffect(requestFocus) {
        if (requestFocus) {
            focusRequester.requestFocus()
            onFocused()
        }
    }
    val borderColor = if (isFocused) colors.accent else colors.borderStrong
    val borderWidth = if (isFocused) 2.dp else 1.dp
    BasicTextField(
        value = if (cents == 0L) "" else cents.toString(),
        onValueChange = onDigitsChange,
        singleLine = true,
        cursorBrush = SolidColor(colors.accent),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        textStyle = CeroTheme.type.body.copy(color = colors.textPrimary),
        interactionSource = interactionSource,
        modifier = Modifier
            .focusRequester(focusRequester)
            .semantics { contentDescription = label },
        decorationBox = { innerTextField ->
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .border(borderWidth, borderColor, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Text(
                    text = formatCents(cents, currency),
                    style = CeroTheme.type.rowAmount.copy(fontSize = 17.sp),
                    color = colors.textPrimary,
                )
                Box(
                    Modifier
                        .matchParentSize()
                        .alpha(0f),
                ) { innerTextField() }
            }
        },
    )
}

@Composable
private fun RemainingHint(remainingCents: Long, currency: String) {
    val colors = CeroTheme.colors
    val text = when {
        remainingCents > 0 -> stringResource(R.string.addcost_left_to_assign, formatCents(remainingCents, currency))
        remainingCents < 0 -> stringResource(R.string.addcost_over_total, formatCents(-remainingCents, currency))
        else -> stringResource(R.string.addcost_all_assigned)
    }
    Text(
        text = text,
        style = CeroTheme.type.secondary,
        color = if (remainingCents == 0L) colors.textSecondary else colors.accentText,
        modifier = Modifier.padding(top = Spacing.sm, bottom = Spacing.xs),
    )
}

@Composable
private fun memberName(member: CostMember): String =
    if (member.isYou) stringResource(R.string.addcost_you) else member.name

@Composable
private fun addButtonText(state: AddCostUiState): String =
    if (state.isEditing) {
        stringResource(R.string.addcost_save_changes)
    } else if (state.isEvenSplit) {
        stringResource(R.string.addcost_add_each, formatCents(state.equalShareCents, state.currency))
    } else {
        stringResource(R.string.addcost_add_total, formatCents(state.amountCents, state.currency))
    }

@Composable
private fun CurrencyChip(currency: String, onClick: () -> Unit) {
    val colors = CeroTheme.colors
    val label = stringResource(R.string.addcost_cd_currency, currency)
    Text(
        text = currency,
        style = CeroTheme.type.secondary,
        color = colors.textPrimary,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .border(1.dp, colors.borderStrong, RoundedCornerShape(50))
            .clickable(onClick = withHaptic(CeroHaptic.Tap, onClick))
            .semantics { contentDescription = label }
            .padding(horizontal = 14.dp, vertical = 6.dp),
    )
}

@Composable
private fun ConversionSection(
    state: AddCostUiState,
    onEditRate: () -> Unit,
    onRateChange: (String) -> Unit,
    onUseMarketRate: () -> Unit,
) {
    val colors = CeroTheme.colors
    val converted = state.convertedCents
    if (!state.showsRateInput) {
        val rate = state.rate ?: return
        val editLabel = stringResource(R.string.addcost_edit_rate)
        Text(
            text = stringResource(
                R.string.addcost_conversion,
                formatCents(converted ?: 0L, state.groupCurrency),
                state.currency,
                formatRate(rate),
                state.groupCurrency,
            ) + " · " + editLabel,
            style = CeroTheme.type.secondary,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = withHaptic(CeroHaptic.Tap, onEditRate))
                .padding(horizontal = 8.dp, vertical = 4.dp),
        )
        return
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.addcost_rate_prefix, state.currency),
                style = CeroTheme.type.secondary,
                color = colors.textSecondary,
            )
            RateField(
                text = state.rateText.orEmpty(),
                label = stringResource(R.string.addcost_cd_rate, state.currency, state.groupCurrency),
                onTextChange = onRateChange,
            )
            Text(text = state.groupCurrency, style = CeroTheme.type.secondary, color = colors.textSecondary)
        }
        when {
            state.rate != null && converted != null -> Text(
                text = stringResource(R.string.addcost_converted_total, formatCents(converted, state.groupCurrency)),
                style = CeroTheme.type.secondary,
                color = colors.textSecondary,
            )
            state.marketRate == null -> Text(
                text = stringResource(R.string.addcost_no_rate_hint),
                style = CeroTheme.type.secondary,
                color = colors.accentText,
                textAlign = TextAlign.Center,
            )
        }
        if (state.marketRate != null) {
            Text(
                text = stringResource(R.string.addcost_use_market_rate),
                style = CeroTheme.type.secondary,
                color = colors.accentText,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = withHaptic(CeroHaptic.Tap, onUseMarketRate))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun RateField(text: String, label: String, onTextChange: (String) -> Unit) {
    val colors = CeroTheme.colors
    val focusRequester = remember { FocusRequester() }
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    BasicTextField(
        value = text,
        onValueChange = onTextChange,
        singleLine = true,
        cursorBrush = SolidColor(colors.accent),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        textStyle = CeroTheme.type.body.copy(color = colors.textPrimary, textAlign = TextAlign.Center),
        interactionSource = interactionSource,
        modifier = Modifier
            .width(96.dp)
            .focusRequester(focusRequester)
            .semantics { contentDescription = label },
        decorationBox = { innerTextField ->
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .border(if (isFocused) 2.dp else 1.dp, if (isFocused) colors.accent else colors.borderStrong, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) { innerTextField() }
        },
    )
}

private const val ADD_COST_INTRO_MILLIS = 900L

@Preview(showBackground = true, backgroundColor = 0xFF1A1B1A, widthDp = 390, heightDp = 844)
@Composable
private fun AddCostDarkPreview() {
    CeroTheme(darkTheme = true) { AddCostContent(state = SampleAddCostUiState) }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun AddCostLightPreview() {
    CeroTheme(darkTheme = false) { AddCostContent(state = SampleAddCostUiState) }
}
