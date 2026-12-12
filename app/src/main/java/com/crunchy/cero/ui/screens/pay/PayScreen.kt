package com.crunchy.cero.ui.screens.pay

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.crunchy.cero.services.payments.LaunchResult
import com.crunchy.cero.ui.components.SelectionMark
import com.crunchy.cero.ui.components.CeroHaptic
import com.crunchy.cero.ui.components.withHaptic
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.crunchy.cero.R
import com.crunchy.cero.services.payments.PaymentLauncher
import com.crunchy.cero.ui.components.Avatar
import com.crunchy.cero.ui.components.CeroIcon
import com.crunchy.cero.ui.components.ListRow
import com.crunchy.cero.ui.components.PaymentBadge
import com.crunchy.cero.ui.components.ScreenTopBar
import com.crunchy.cero.ui.components.SectionHeader
import com.crunchy.cero.ui.components.TitleSubtitle
import com.crunchy.cero.ui.components.currencySymbol
import com.crunchy.cero.ui.components.formatCents
import com.crunchy.cero.ui.screens.paymentmethods.PaymentMethod
import com.crunchy.cero.ui.theme.CeroTheme
import com.crunchy.cero.ui.theme.Sizes
import com.crunchy.cero.ui.theme.Spacing


@Composable
fun PayScreen(
    groupId: String,
    payeeId: String,
    amountCents: Long,
    modifier: Modifier = Modifier,
    viewModel: PayScreenViewModel = hiltViewModel<PayScreenViewModel, PayScreenViewModel.Factory>(
        creationCallback = { factory -> factory.create(groupId, payeeId, amountCents) },
    ),
    onBack: () -> Unit = {},
    onPaymentConfirmed: (PaymentMethod) -> Unit = {},
    onContinue: (PaymentMethod) -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val note = stringResource(R.string.pay_note, state.groupName.ifBlank { state.payeeName })
    var awaitingReturn by rememberSaveable { mutableStateOf(false) }
    val continueToConfirm = {
        awaitingReturn = false
        onContinue(state.selectedMethod)
        viewModel.resetAfterLeaving()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (awaitingReturn && state.isConfirmed) continueToConfirm()
    }
    PayContent(
        state = state,
        modifier = modifier,
        onBack = onBack,
        onSelectMethod = viewModel::selectMethod,
        onConfirm = {
            viewModel.confirm()
            onPaymentConfirmed(state.selectedMethod)
            val link = if (state.selectedMethod.isCash) null else viewModel.paymentLink(note)
            scope.launch {
                if (link == null) {
                    delay(RECORD_PAUSE_MS)
                    continueToConfirm()
                } else {
                    delay(OPEN_APP_DELAY_MS)
                    val result = PaymentLauncher.open(context, link)
                    viewModel.onLaunchResult(result)
                    awaitingReturn = result != LaunchResult.Failed
                }
            }
        },
        onContinue = continueToConfirm,
    )
}

@Composable
fun PayContent(
    state: PayUiState,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onSelectMethod: (PaymentMethod) -> Unit = {},
    onConfirm: () -> Unit = {},
    onContinue: () -> Unit = {},
) {
    val colors = CeroTheme.colors
    val amount = formatCents(state.amountCents, state.currency)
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
            ScreenTopBar(
                title = stringResource(R.string.pay_title),
                icon = R.drawable.ic_back,
                iconDescription = stringResource(R.string.cd_back),
                onIconClick = onBack,
            )
            PaySummary(state = state, modifier = Modifier.padding(top = 26.dp))
            SectionHeader(
                title = stringResource(R.string.pay_pay_with),
                modifier = Modifier.padding(top = 30.dp),
            ) {
                Text(
                    text = stringResource(R.string.pay_found_on_phone),
                    style = CeroTheme.type.secondary,
                    color = colors.textSecondary,
                )
            }
            if (state.payeeHasNoApps && state.payeeName.isNotBlank()) {
                Text(
                    text = stringResource(R.string.pay_no_apps, state.payeeName),
                    style = CeroTheme.type.secondary,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(top = Spacing.sm, bottom = Spacing.sm, start = 4.dp, end = 4.dp),
                )
            }
            Column(Modifier.selectableGroup()) {
                state.methods.forEach { method ->
                    PayMethodRow(
                        method = method,
                        subtitle = if (method.isCash || method.handle == null) {
                            stringResource(R.string.pay_cash_subtitle)
                        } else {
                            stringResource(R.string.pay_opens_with, amount, method.handle)
                        },
                        selected = method.id == state.selectedMethodId,
                        enabled = !state.isConfirmed,
                        onClick = { onSelectMethod(method) },
                    )
                }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.screenMargin)
                .padding(top = Spacing.sm, bottom = Spacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val method = state.selectedMethod
            val label = when {
                method.isCash && state.isConfirmed -> stringResource(R.string.pay_recorded_cash)
                method.isCash -> stringResource(R.string.pay_slide_to_record_cash)
                state.isConfirmed -> stringResource(R.string.pay_opening, method.name)
                else -> stringResource(R.string.pay_slide_to_pay, method.name)
            }
            SlideToConfirm(label = label, confirmed = state.isConfirmed, onConfirm = onConfirm)
            if (state.openFailedFor != null) {
                Text(
                    text = stringResource(R.string.pay_open_failed, state.openFailedFor),
                    style = CeroTheme.type.secondary,
                    color = colors.errorText,
                    modifier = Modifier.padding(top = Spacing.sm),
                )
            }
            AnimatedVisibility(
                visible = state.isConfirmed && !state.selectedMethod.isCash,
                enter = fadeIn(tween(220, delayMillis = 500)) + expandVertically(),
                exit = fadeOut(tween(120)) + shrinkVertically(),
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = Spacing.xs)
                        .height(Sizes.iconButton)
                        .clip(CircleShape)
                        .clickable(onClick = withHaptic(CeroHaptic.Tap, onContinue))
                        .padding(horizontal = Spacing.md),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.pay_continue),
                        style = CeroTheme.type.secondary.copy(fontWeight = FontWeight.Medium),
                        color = colors.textSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun PaySummary(state: PayUiState, modifier: Modifier = Modifier) {
    val colors = CeroTheme.colors
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val youDescription = stringResource(R.string.pay_cd_you)
            Avatar(
                animal = state.payerAvatar,
                size = Sizes.avatarHeader,
                modifier = Modifier.semantics { contentDescription = youDescription },
            )
            CeroIcon(icon = R.drawable.ic_pay_arrow_long, size = 34.dp, tint = colors.textMuted)
            Avatar(
                animal = state.payeeAvatar,
                size = Sizes.avatarHeader,
                modifier = Modifier.semantics { contentDescription = state.payeeName },
            )
        }
        PayAmount(cents = state.amountCents, currency = state.currency, modifier = Modifier.padding(top = 6.dp))
        Text(
            text = stringResource(
                R.string.pay_you_pay,
                state.payeeName,
                if (state.isDirectGroup) stringResource(R.string.direct_balance_name) else state.groupName,
            ),
            style = CeroTheme.type.bodySmall,
            color = colors.textPrimary,
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Box(Modifier.size(14.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(12.5.dp)
                        .border(2.5.dp, colors.accentText, CircleShape),
                )
            }
            Text(
                text = stringResource(R.string.pay_brings_to_zero),
                style = CeroTheme.type.secondary,
                color = colors.textSecondary,
            )
        }
    }
}

@Composable
private fun PayAmount(cents: Long, currency: String, modifier: Modifier = Modifier) {
    val colors = CeroTheme.colors
    val affix = SpanStyle(fontSize = 26.sp, color = colors.textSecondary, letterSpacing = 0.sp)
    Text(
        text = buildAnnotatedString {
            withStyle(affix) { append(currencySymbol(currency)) }
            withStyle(SpanStyle(fontSize = 68.sp, color = colors.textPrimary)) { append((cents / 100).toString()) }
            withStyle(affix) { append(".%02d".format(cents % 100)) }
        },
        style = CeroTheme.type.displayAmount.copy(lineHeight = 68.sp),
        modifier = modifier,
    )
}

@Composable
private fun PayMethodRow(
    method: PaymentMethod,
    subtitle: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    ListRow(
        height = 66.dp,
        modifier = Modifier.selectable(
            selected = selected,
            enabled = enabled,
            role = Role.RadioButton,
            onClick = withHaptic(CeroHaptic.Select, onClick),
        ),
        leading = { PaymentBadge(methodId = method.id, fallbackLetter = method.badge, size = Sizes.avatarPicker, cornerRadius = 12.dp) },
        trailing = { SelectionMark(selected) },
    ) {
        TitleSubtitle(title = method.name, subtitle = subtitle)
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF1A1B1A, widthDp = 390, heightDp = 844)
@Composable
private fun PayDarkPreview() {
    CeroTheme(darkTheme = true) { PayContent(state = SamplePayUiState) }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun PayLightPreview() {
    CeroTheme(darkTheme = false) { PayContent(state = SamplePayUiState) }
}

@Preview(showBackground = true, backgroundColor = 0xFF1A1B1A, widthDp = 390, heightDp = 844)
@Composable
private fun PayConfirmedDarkPreview() {
    CeroTheme(darkTheme = true) { PayContent(state = SamplePayUiState.copy(isConfirmed = true)) }
}

private const val OPEN_APP_DELAY_MS = 450L
private const val RECORD_PAUSE_MS = 700L
