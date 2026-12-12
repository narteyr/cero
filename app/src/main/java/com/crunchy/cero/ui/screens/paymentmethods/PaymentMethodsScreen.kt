package com.crunchy.cero.ui.screens.paymentmethods

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.crunchy.cero.R
import com.crunchy.cero.ui.components.CeroIcon
import com.crunchy.cero.ui.components.ListRow
import com.crunchy.cero.ui.components.ScreenTopBar
import com.crunchy.cero.ui.components.SearchField
import com.crunchy.cero.ui.components.SectionHeader
import com.crunchy.cero.ui.theme.BricolageGrotesque
import com.crunchy.cero.ui.theme.CeroTheme
import com.crunchy.cero.ui.theme.Spacing

@Composable
fun PaymentMethodsScreen(
    modifier: Modifier = Modifier,
    viewModel: PaymentMethodsScreenViewModel = hiltViewModel(),
    onBack: () -> Unit = {},
    onPaymentMethod: (PaymentMethod) -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    PaymentMethodsContent(
        state = state,
        modifier = modifier,
        onBack = onBack,
        onQueryChange = viewModel::onQueryChange,
        onPaymentMethod = onPaymentMethod,
    )
}

@Composable
fun PaymentMethodsContent(
    state: PaymentMethodsUiState,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onQueryChange: (String) -> Unit = {},
    onPaymentMethod: (PaymentMethod) -> Unit = {},
) {
    val colors = CeroTheme.colors
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .padding(horizontal = Spacing.screenMargin)
            .padding(top = Spacing.lg),
    ) {
        ScreenTopBar(
            title = stringResource(R.string.how_i_get_paid),
            icon = R.drawable.ic_back,
            iconDescription = stringResource(R.string.cd_back),
            onIconClick = onBack,
        )
        SearchField(
            value = state.query,
            onValueChange = onQueryChange,
            placeholder = stringResource(R.string.search_payment_apps),
            modifier = Modifier.padding(top = 22.dp),
        )
        Text(
            text = stringResource(R.string.friends_see_these),
            style = CeroTheme.type.secondary,
            color = colors.textSecondary,
            modifier = Modifier.padding(top = 10.dp, start = 4.dp, end = 4.dp),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            if (state.connected.isNotEmpty()) {
                SectionHeader(title = stringResource(R.string.connected), modifier = Modifier.padding(top = 22.dp))
                state.connected.forEach { method ->
                    PaymentMethodRow(method = method, onClick = { onPaymentMethod(method) })
                }
            }
            if (state.available.isNotEmpty()) {
                SectionHeader(title = stringResource(R.string.more_payment_apps), modifier = Modifier.padding(top = 22.dp))
                state.available.forEach { method ->
                    PaymentMethodRow(method = method, onClick = { onPaymentMethod(method) })
                }
            }
            if (state.isEmpty) {
                Text(
                    text = stringResource(R.string.no_payment_apps_match, state.query.trim()),
                    style = CeroTheme.type.secondary,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(top = 22.dp, start = 4.dp, end = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun PaymentMethodRow(method: PaymentMethod, onClick: () -> Unit) {
    val colors = CeroTheme.colors
    ListRow(
        height = 54.dp,
        onClick = onClick,
        leading = { PaymentBadge(method.badge) },
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                if (method.handle != null) {
                    Text(
                        text = method.handle,
                        style = CeroTheme.type.bodySmall.copy(fontSize = 14.sp),
                        color = colors.textSecondary,
                    )
                } else {
                    Text(
                        text = stringResource(R.string.add),
                        style = CeroTheme.type.bodySmall.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium),
                        color = colors.accentText,
                    )
                }
                CeroIcon(icon = R.drawable.ic_chevron_right, size = 16.dp, tint = colors.textSecondary)
            }
        },
    ) {
        Text(text = method.name, style = CeroTheme.type.body, color = colors.textPrimary)
    }
}

@Composable
private fun PaymentBadge(letter: String) {
    val colors = CeroTheme.colors
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.border, shape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = letter,
            fontFamily = BricolageGrotesque,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            color = colors.textPrimary,
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF1A1B1A, widthDp = 390, heightDp = 844)
@Composable
private fun PaymentMethodsDarkPreview() {
    CeroTheme(darkTheme = true) { PaymentMethodsContent(state = SamplePaymentMethodsUiState) }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun PaymentMethodsLightPreview() {
    CeroTheme(darkTheme = false) { PaymentMethodsContent(state = SamplePaymentMethodsUiState) }
}
