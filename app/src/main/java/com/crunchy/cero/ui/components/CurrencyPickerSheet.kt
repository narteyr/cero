package com.crunchy.cero.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.crunchy.cero.R
import com.crunchy.cero.ui.theme.CeroTheme
import com.crunchy.cero.ui.theme.Spacing
import java.util.Currency
import java.util.Locale

data class CurrencyOption(val code: String, val name: String, val symbol: String)

fun availableCurrencies(locale: Locale = Locale.getDefault()): List<CurrencyOption> =
    Currency.getAvailableCurrencies()
        .filter { it.defaultFractionDigits >= 0 }
        .map { CurrencyOption(it.currencyCode, it.getDisplayName(locale), it.getSymbol(locale)) }
        .sortedBy { it.code }

fun List<CurrencyOption>.search(query: String): List<CurrencyOption> {
    val q = query.trim()
    if (q.isEmpty()) return this
    return filter { it.code.contains(q, ignoreCase = true) || it.name.contains(q, ignoreCase = true) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CurrencyPickerSheet(
    selected: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = CeroTheme.colors
    val all = remember { availableCurrencies() }
    var query by rememberSaveable { mutableStateOf("") }
    val shown = remember(query) {
        val matches = all.search(query)
        matches.filter { it.code == selected } + matches.filter { it.code != selected }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.background,
        contentColor = colors.textPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
                .navigationBarsPadding()
                .padding(horizontal = Spacing.screenMargin),
        ) {
            Text(
                text = stringResource(R.string.currency_picker_title),
                style = CeroTheme.type.body,
                color = colors.textPrimary,
                modifier = Modifier.padding(bottom = Spacing.sm),
            )
            SearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = stringResource(R.string.currency_search_hint),
                modifier = Modifier.padding(bottom = Spacing.sm),
            )
            if (shown.isEmpty()) {
                Text(
                    text = stringResource(R.string.currency_none_found),
                    style = CeroTheme.type.secondary,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(top = Spacing.md),
                )
            }
            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                items(shown, key = { it.code }) { option ->
                    ListRow(
                        height = 56.dp,
                        onClick = { onSelect(option.code) },
                        leading = {
                            Text(
                                text = option.code,
                                style = CeroTheme.type.body,
                                color = colors.textPrimary,
                                modifier = Modifier.width(52.dp),
                            )
                        },
                        trailing = {
                            if (option.code == selected) {
                                CeroIcon(icon = R.drawable.ic_check, size = 18.dp, tint = colors.accent)
                            }
                        },
                    ) {
                        Text(
                            text = stringResource(R.string.currency_name_symbol, option.name, option.symbol),
                            style = CeroTheme.type.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                }
            }
        }
    }
}
