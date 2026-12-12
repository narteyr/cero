package com.crunchy.cero.ui.screens.paymentmethods

import com.crunchy.cero.ui.components.CeroHaptic
import com.crunchy.cero.ui.components.withHaptic
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.crunchy.cero.R
import com.crunchy.cero.ui.components.PaymentBadge
import com.crunchy.cero.ui.components.PrimaryButton
import com.crunchy.cero.ui.theme.CeroTheme
import com.crunchy.cero.ui.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HandleEditorSheet(
    editor: HandleEditor,
    onDraftChange: (String) -> Unit,
    onSave: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = CeroTheme.colors
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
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
                .imePadding()
                .padding(horizontal = Spacing.screenMargin)
                .padding(bottom = Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                PaymentBadge(methodId = editor.app.id, fallbackLetter = editor.app.badge, size = 40.dp, cornerRadius = 12.dp)
                Text(
                    text = stringResource(R.string.handle_sheet_title, editor.app.name),
                    style = CeroTheme.type.body,
                    color = colors.textPrimary,
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(CircleShape)
                    .background(colors.surface)
                    .border(1.dp, if (editor.showError) colors.error else colors.border, CircleShape)
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = editor.app.handlePrefix, style = CeroTheme.type.body, color = colors.textMuted)
                Box(Modifier.weight(1f)) {
                    if (editor.draft.isEmpty()) {
                        Text(
                            text = stringResource(R.string.handle_sheet_hint),
                            style = CeroTheme.type.body,
                            color = colors.textMuted,
                        )
                    }
                    BasicTextField(
                        value = editor.draft,
                        onValueChange = onDraftChange,
                        singleLine = true,
                        textStyle = CeroTheme.type.body.copy(color = colors.textPrimary),
                        cursorBrush = SolidColor(colors.accent),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.None,
                            autoCorrectEnabled = false,
                            keyboardType = KeyboardType.Ascii,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(onDone = { onSave() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focus),
                    )
                }
            }
            val preview = editor.preview
            Text(
                text = when {
                    editor.showError -> stringResource(R.string.handle_sheet_invalid, editor.app.name)
                    preview != null -> stringResource(R.string.handle_sheet_preview, preview)
                    else -> stringResource(R.string.handle_sheet_empty)
                },
                style = CeroTheme.type.secondary,
                color = if (editor.showError) colors.errorText else colors.textSecondary,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            PrimaryButton(
                text = stringResource(R.string.handle_sheet_save),
                onClick = onSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Spacing.sm),
            )
            if (editor.hasSaved) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(CircleShape)
                        .clickable(onClick = withHaptic(CeroHaptic.Tap, onRemove)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.handle_sheet_remove),
                        style = CeroTheme.type.bodySmall,
                        color = colors.errorText,
                    )
                }
            }
        }
    }
}
