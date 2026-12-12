package com.crunchy.cero.ui.screens.settings

import com.crunchy.cero.ui.components.CeroHaptic
import com.crunchy.cero.ui.components.withHaptic
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.crunchy.cero.R
import com.crunchy.cero.ui.components.PrimaryButton
import com.crunchy.cero.ui.theme.CeroTheme
import com.crunchy.cero.ui.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeleteAccountSheet(
    dialog: DeleteAccountDialog,
    isDeleting: Boolean,
    @StringRes errorRes: Int?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = CeroTheme.colors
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
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            val title: String
            val body: String
            when (dialog) {
                DeleteAccountDialog.Confirm -> {
                    title = stringResource(R.string.delete_account_title)
                    body = stringResource(R.string.delete_account_body)
                }
                is DeleteAccountDialog.Unsettled -> {
                    title = stringResource(R.string.delete_account_unsettled_title)
                    body = if (dialog.openBalances > 0) {
                        pluralStringResource(R.plurals.delete_account_unsettled_body, dialog.openBalances, dialog.openBalances)
                    } else {
                        stringResource(R.string.delete_account_unsettled_generic)
                    }
                }
            }
            Text(text = title, style = CeroTheme.type.body, color = colors.textPrimary)
            Text(text = body, style = CeroTheme.type.secondary, color = colors.textSecondary)
            if (errorRes != null) {
                Text(text = stringResource(errorRes), style = CeroTheme.type.secondary, color = colors.errorText)
            }
            when (dialog) {
                DeleteAccountDialog.Confirm -> {
                    PrimaryButton(
                        text = stringResource(if (isDeleting) R.string.delete_account_deleting else R.string.delete_account_confirm),
                        onClick = onConfirm,
                        enabled = !isDeleting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = Spacing.sm),
                    )
                    SheetTextButton(text = stringResource(R.string.delete_account_cancel), enabled = !isDeleting, onClick = onDismiss)
                }
                is DeleteAccountDialog.Unsettled -> {
                    PrimaryButton(
                        text = stringResource(R.string.delete_account_ok),
                        onClick = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = Spacing.sm),
                    )
                }
            }
        }
    }
}

@Composable
private fun SheetTextButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = withHaptic(CeroHaptic.Tap, onClick)),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, style = CeroTheme.type.body, color = CeroTheme.colors.textSecondary)
    }
}
