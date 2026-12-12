package com.crunchy.cero.ui.screens.receipt

import com.crunchy.cero.ui.components.CeroHaptic
import com.crunchy.cero.ui.components.withHaptic
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.crunchy.cero.R
import com.crunchy.cero.ui.components.PrimaryButton
import com.crunchy.cero.ui.components.formatCents
import com.crunchy.cero.ui.theme.CeroTheme
import com.crunchy.cero.ui.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptEditSheet(
    title: String,
    initialName: String?,
    initialCents: Long,
    currency: String,
    onSave: (name: String, cents: Long) -> Unit,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null,
    amountLabel: String = stringResource(R.string.receipt_price),
    saveLabel: String = stringResource(R.string.receipt_save),
) {
    val colors = CeroTheme.colors
    var name by rememberSaveable { mutableStateOf(initialName.orEmpty()) }
    var cents by rememberSaveable { mutableStateOf(initialCents) }
    val hasName = initialName != null
    val canSave = (!hasName || name.isNotBlank()) && (cents > 0 || !hasName)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.background,
        contentColor = colors.textPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = Spacing.screenMargin)
                .padding(bottom = Spacing.lg),
        ) {
            Text(text = title, style = CeroTheme.type.body, color = colors.textPrimary, modifier = Modifier.padding(bottom = Spacing.md))
            if (hasName) {
                EditField(
                    value = name,
                    label = stringResource(R.string.receipt_item_name),
                    onValueChange = { name = it.take(60) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    focusFirst = true,
                )
            }
            EditField(
                value = if (cents == 0L) "" else cents.toString(),
                label = amountLabel,
                display = formatCents(cents, currency),
                onValueChange = { digits -> cents = digits.filter { it.isDigit() }.trimStart('0').take(9).toLongOrNull() ?: 0L },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                focusFirst = !hasName,
                modifier = Modifier.padding(top = Spacing.sm),
            )
            PrimaryButton(
                text = saveLabel,
                onClick = { onSave(name, cents) },
                enabled = canSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Spacing.lg),
            )
            if (onDelete != null) {
                Text(
                    text = stringResource(R.string.receipt_delete_item),
                    style = CeroTheme.type.body,
                    color = colors.errorText,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = Spacing.md)
                        .clickable(onClick = withHaptic(CeroHaptic.Tap, onDelete))
                        .padding(Spacing.xs),
                )
            }
        }
    }
}

@Composable
private fun EditField(
    value: String,
    label: String,
    onValueChange: (String) -> Unit,
    keyboardOptions: KeyboardOptions,
    modifier: Modifier = Modifier,
    display: String? = null,
    focusFirst: Boolean = false,
) {
    val colors = CeroTheme.colors
    val focusRequester = remember { FocusRequester() }
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    if (focusFirst) {
        LaunchedEffect(Unit) { focusRequester.requestFocus() }
    }
    Column(modifier = modifier.fillMaxWidth()) {
        Text(text = label, style = CeroTheme.type.secondary, color = colors.textSecondary, modifier = Modifier.padding(bottom = 4.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            cursorBrush = SolidColor(colors.accent),
            keyboardOptions = keyboardOptions,
            textStyle = CeroTheme.type.body.copy(color = colors.textPrimary),
            interactionSource = interactionSource,
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .semantics { contentDescription = label },
            decorationBox = { innerTextField ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(if (isFocused) 2.dp else 1.dp, if (isFocused) colors.accent else colors.borderStrong, RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    if (display != null) {
                        Text(text = display, style = CeroTheme.type.body, color = colors.textPrimary)
                        Box(Modifier.alpha(0f)) { innerTextField() }
                    } else {
                        innerTextField()
                    }
                }
            },
        )
    }
}
