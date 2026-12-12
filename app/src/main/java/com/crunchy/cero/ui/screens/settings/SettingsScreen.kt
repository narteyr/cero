package com.crunchy.cero.ui.screens.settings

import androidx.annotation.StringRes
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.crunchy.cero.R
import com.crunchy.cero.ui.components.Avatar
import com.crunchy.cero.ui.components.CeroIcon
import com.crunchy.cero.ui.components.CeroTab
import com.crunchy.cero.ui.components.CeroTabBar
import com.crunchy.cero.ui.components.CurrencyPickerSheet
import com.crunchy.cero.ui.components.ListRow
import com.crunchy.cero.ui.components.OutlinePillButton
import com.crunchy.cero.ui.components.ScreenTopBar
import com.crunchy.cero.ui.components.SectionHeader
import com.crunchy.cero.ui.components.currencySymbol
import com.crunchy.cero.ui.theme.BricolageGrotesque
import com.crunchy.cero.ui.theme.CeroTheme
import com.crunchy.cero.ui.theme.Spacing

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    viewModel: SettingsScreenViewModel = hiltViewModel(),
    onBack: () -> Unit = {},
    onEditProfile: () -> Unit = {},
    onPaymentMethods: () -> Unit = {},
    onSignOut: () -> Unit = {},
    onDeleteAccount: () -> Unit = {},
    onHome: () -> Unit = {},
    onFriends: () -> Unit = {},
    onAddCost: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    if (state.isPickingCurrency) {
        CurrencyPickerSheet(
            selected = state.currency,
            onSelect = viewModel::setHomeCurrency,
            onDismiss = viewModel::closeCurrencyPicker,
        )
    }
    SettingsContent(
        state = state,
        modifier = modifier,
        onBack = onBack,
        onEditProfile = onEditProfile,
        onPaymentMethods = onPaymentMethods,
        onAppearanceChange = viewModel::setAppearance,
        onCurrency = viewModel::openCurrencyPicker,
        onPaymentRemindersChange = viewModel::setPaymentReminders,
        onSignOut = {
            viewModel.signOut()
            onSignOut()
        },
        onDeleteAccount = onDeleteAccount,
        onHome = onHome,
        onFriends = onFriends,
        onAddCost = onAddCost,
    )
}

@Composable
fun SettingsContent(
    state: SettingsUiState,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onEditProfile: () -> Unit = {},
    onPaymentMethods: () -> Unit = {},
    onAppearanceChange: (Appearance) -> Unit = {},
    onCurrency: () -> Unit = {},
    onPaymentRemindersChange: (Boolean) -> Unit = {},
    onSignOut: () -> Unit = {},
    onDeleteAccount: () -> Unit = {},
    onHome: () -> Unit = {},
    onFriends: () -> Unit = {},
    onAddCost: () -> Unit = {},
) {
    val colors = CeroTheme.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding(),
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.screenMargin)
            .padding(top = Spacing.lg),
    ) {
        ScreenTopBar(
            title = stringResource(R.string.settings),
            icon = R.drawable.ic_back,
            iconDescription = stringResource(R.string.cd_back),
            onIconClick = onBack,
        )
        ProfileCard(
            state = state,
            onEdit = onEditProfile,
            modifier = Modifier.padding(top = 18.dp),
        )

        SettingsSectionHeader(R.string.payments, Modifier.padding(top = 20.dp))
        ListRow(height = 54.dp, onClick = onPaymentMethods, leading = {}, trailing = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                RowValue(stringResource(R.string.connected_count, state.connectedPaymentCount))
                Chevron()
            }
        }) {
            RowLabel(stringResource(R.string.how_i_get_paid))
        }

        SettingsSectionHeader(R.string.preferences, Modifier.padding(top = Spacing.lg))
        ListRow(height = 58.dp, leading = {}, trailing = {
            AppearanceSelector(selected = state.appearance, onSelect = onAppearanceChange)
        }) {
            RowLabel(stringResource(R.string.appearance))
        }
        ListRow(height = 54.dp, onClick = onCurrency, leading = {}, trailing = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                RowValue(stringResource(R.string.currency_code_symbol, state.currency, currencySymbol(state.currency)))
                Chevron()
            }
        }) {
            RowLabel(stringResource(R.string.default_currency))
        }
        ListRow(
            height = 54.dp,
            leading = {},
            trailing = { CeroSwitch(checked = state.paymentReminders) },
            modifier = Modifier.toggleable(
                value = state.paymentReminders,
                role = Role.Switch,
                onValueChange = onPaymentRemindersChange,
            ),
        ) {
            RowLabel(stringResource(R.string.payment_reminders))
        }

        SettingsSectionHeader(R.string.account, Modifier.padding(top = Spacing.lg))
        ListRow(height = 50.dp, onClick = onSignOut, leading = {}, trailing = { Chevron() }) {
            RowLabel(stringResource(R.string.sign_out))
        }
        ListRow(height = 50.dp, onClick = onDeleteAccount, leading = {}, trailing = { Chevron() }) {
            RowLabel(stringResource(R.string.delete_account), muted = true)
        }

        Text(
            text = stringResource(R.string.app_version, state.appVersion),
            style = CeroTheme.type.caption.copy(letterSpacing = 0.sp),
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = Spacing.xxl, bottom = 26.dp + TabBarClearance),
        )
    }
    CeroTabBar(
        selected = CeroTab.Home,
        onSelect = { tab -> if (tab == CeroTab.Home) onHome() else if (tab == CeroTab.Friends) onFriends() },
        onAdd = onAddCost,
        modifier = Modifier.align(Alignment.BottomCenter),
    )
    }
}

private val TabBarClearance = 90.dp

@Composable
private fun ProfileCard(state: SettingsUiState, onEdit: () -> Unit, modifier: Modifier = Modifier) {
    val colors = CeroTheme.colors
    val shape = RoundedCornerShape(26.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.hairline, shape)
            .padding(horizontal = Spacing.lg, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Avatar(animal = state.avatar, size = 56.dp)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = state.displayName,
                fontFamily = BricolageGrotesque,
                fontWeight = FontWeight.SemiBold,
                fontSize = 22.sp,
                letterSpacing = (-0.3).sp,
                color = colors.textPrimary,
            )
            Text(
                text = stringResource(R.string.username_handle, state.username),
                style = CeroTheme.type.bodySmall.copy(fontSize = 14.sp),
                color = colors.textSecondary,
            )
        }
        OutlinePillButton(text = stringResource(R.string.edit), onClick = onEdit)
    }
}

@Composable
private fun SettingsSectionHeader(
    @StringRes title: Int,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {},
) {
    SectionHeader(title = stringResource(title), modifier = modifier.height(30.dp)) { trailing() }
}

@Composable
private fun AppearanceSelector(selected: Appearance, onSelect: (Appearance) -> Unit) {
    val colors = CeroTheme.colors
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(colors.surface)
            .border(1.dp, colors.hairline, CircleShape)
            .padding(3.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Appearance.entries.forEach { option ->
            val isSelected = option == selected
            Box(
                modifier = Modifier
                    .height(28.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) colors.textPrimary else colors.surface)
                    .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(option) })
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(option.labelRes),
                    style = CeroTheme.type.secondary.copy(
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    color = if (isSelected) colors.background else colors.textSecondary,
                )
            }
        }
    }
}

private val Appearance.labelRes: Int
    get() = when (this) {
        Appearance.System -> R.string.appearance_system
        Appearance.Dark -> R.string.appearance_dark
        Appearance.Light -> R.string.appearance_light
    }

@Composable
private fun CeroSwitch(checked: Boolean) {
    val colors = CeroTheme.colors
    val knobSize: Dp = 26.dp
    val offset by animateDpAsState(if (checked) 20.dp else 0.dp, label = "switch")
    Box(
        modifier = Modifier
            .width(52.dp)
            .height(32.dp)
            .clip(CircleShape)
            .background(if (checked) colors.accent else colors.border)
            .padding(3.dp),
    ) {
        Box(
            modifier = Modifier
                .padding(start = offset)
                .size(knobSize)
                .clip(CircleShape)
                .background(if (checked) colors.background else colors.textSecondary),
        )
    }
}

@Composable
private fun RowLabel(text: String, muted: Boolean = false) {
    Text(
        text = text,
        style = CeroTheme.type.body,
        color = if (muted) CeroTheme.colors.textSecondary else CeroTheme.colors.textPrimary,
    )
}

@Composable
private fun RowValue(text: String) {
    Text(
        text = text,
        style = CeroTheme.type.bodySmall.copy(fontSize = 14.sp),
        color = CeroTheme.colors.textSecondary,
    )
}

@Composable
private fun Chevron() {
    CeroIcon(icon = R.drawable.ic_chevron_right, size = 16.dp, tint = CeroTheme.colors.textSecondary)
}

@Preview(showBackground = true, backgroundColor = 0xFF1A1B1A, widthDp = 390, heightDp = 844)
@Composable
private fun SettingsDarkPreview() {
    CeroTheme(darkTheme = true) { SettingsContent(state = SampleSettingsUiState) }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun SettingsLightPreview() {
    CeroTheme(darkTheme = false) { SettingsContent(state = SampleSettingsUiState.copy(appearance = Appearance.Light)) }
}
