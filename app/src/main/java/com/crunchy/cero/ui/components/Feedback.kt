package com.crunchy.cero.ui.components

import androidx.compose.runtime.LaunchedEffect
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crunchy.cero.R
import com.crunchy.cero.ui.theme.CeroTheme
import com.crunchy.cero.ui.theme.Spacing

enum class ToastTone { Success, Failure }

private val ToastShape = RoundedCornerShape(24.dp)

@Composable
fun OfflineStatusPill(
    modifier: Modifier = Modifier,
    text: String = stringResource(R.string.feedback_offline),
) {
    val colors = CeroTheme.colors
    Row(
        modifier = modifier
            .semantics { liveRegion = LiveRegionMode.Polite }
            .height(32.dp)
            .clip(CircleShape)
            .background(colors.statusSurface)
            .border(1.dp, colors.border, CircleShape)
            .padding(start = 10.dp, end = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        CeroIcon(icon = R.drawable.ic_offline, size = 16.dp)
        Text(
            text = text,
            style = CeroTheme.type.secondary.copy(fontWeight = FontWeight.Medium),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun CeroToast(
    title: String,
    message: String,
    tone: ToastTone,
    @DrawableRes icon: Int,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
) {
    val colors = CeroTheme.colors
    val haptic = rememberHaptic()
    LaunchedEffect(title, message, tone) {
        haptic(if (tone == ToastTone.Success) CeroHaptic.Confirm else CeroHaptic.Reject)
    }
    val badgeColor: Color
    val badgeTint: Color
    when (tone) {
        ToastTone.Success -> {
            badgeColor = colors.accent
            badgeTint = colors.onAccent
        }
        ToastTone.Failure -> {
            badgeColor = colors.error
            badgeTint = colors.onError
        }
    }
    Row(
        modifier = modifier
            .semantics { liveRegion = LiveRegionMode.Polite }
            .fillMaxWidth()
            .shadow(
                elevation = if (colors.isDark) 16.dp else 10.dp,
                shape = ToastShape,
                ambientColor = Color.Black,
                spotColor = Color.Black,
            )
            .clip(ToastShape)
            .background(colors.raisedSurface)
            .border(1.dp, colors.border, ToastShape)
            .padding(horizontal = Spacing.md, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(badgeColor),
            contentAlignment = Alignment.Center,
        ) {
            CeroIcon(icon = icon, size = 18.dp, tint = badgeTint)
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = CeroTheme.type.secondary.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = message,
                style = CeroTheme.type.secondary,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (actionLabel != null) {
            Box(
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .widthIn(min = 44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button, onClick = withHaptic(CeroHaptic.Tap, onAction))
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = actionLabel,
                    style = CeroTheme.type.secondary.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = TextDecoration.Underline,
                    ),
                    color = colors.textPrimary,
                )
            }
        }
    }
}

@Composable
fun BackOnlineToast(changesSynced: Int, modifier: Modifier = Modifier) {
    CeroToast(
        title = stringResource(R.string.feedback_back_online),
        message = pluralStringResource(R.plurals.feedback_changes_synced, changesSynced, changesSynced),
        tone = ToastTone.Success,
        icon = R.drawable.ic_check_thin,
        modifier = modifier,
    )
}

@Composable
fun SuccessUndoToast(
    title: String,
    message: String,
    onUndo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CeroToast(
        title = title,
        message = message,
        tone = ToastTone.Success,
        icon = R.drawable.ic_check_thin,
        actionLabel = stringResource(R.string.feedback_undo),
        onAction = onUndo,
        modifier = modifier,
    )
}

@Composable
fun FailureToast(
    title: String,
    message: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int = R.drawable.ic_alert,
) {
    CeroToast(
        title = title,
        message = message,
        tone = ToastTone.Failure,
        icon = icon,
        actionLabel = actionLabel,
        onAction = onAction,
        modifier = modifier,
    )
}

@Composable
fun FieldErrorText(message: String, modifier: Modifier = Modifier) {
    val colors = CeroTheme.colors
    val haptic = rememberHaptic()
    LaunchedEffect(message) { haptic(CeroHaptic.Reject) }
    Row(
        modifier = modifier
            .semantics { liveRegion = LiveRegionMode.Polite }
            .padding(horizontal = Spacing.xl),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm, Alignment.CenterHorizontally),
    ) {
        CeroIcon(icon = R.drawable.ic_alert, size = 15.dp, tint = colors.errorText)
        Text(text = message, style = CeroTheme.type.secondary, color = colors.errorText)
    }
}

fun Modifier.fieldErrorBorder(
    isError: Boolean,
    color: Color,
    shape: Shape = RoundedCornerShape(28.dp),
): Modifier = if (isError) border(1.5.dp, color, shape) else this

@Composable
private fun FeedbackGallery() {
    val colors = CeroTheme.colors
    Column(
        modifier = Modifier
            .background(colors.background)
            .padding(Spacing.screenMargin),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        OfflineStatusPill(Modifier.align(Alignment.CenterHorizontally))
        BackOnlineToast(changesSynced = 2)
        SuccessUndoToast(
            title = stringResource(R.string.feedback_cost_added, "Lisbon trip"),
            message = stringResource(R.string.feedback_cost_split, "$144.00", 3),
            onUndo = {},
        )
        FailureToast(
            title = stringResource(R.string.feedback_save_cost_failed),
            message = stringResource(R.string.feedback_nothing_lost),
            actionLabel = stringResource(R.string.feedback_retry),
            onAction = {},
        )
        FailureToast(
            title = stringResource(R.string.feedback_receipt_failed),
            message = stringResource(R.string.feedback_receipt_failed_hint),
            actionLabel = stringResource(R.string.feedback_retake),
            onAction = {},
            icon = R.drawable.ic_scan_failed,
        )
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(colors.surface)
                    .fieldErrorBorder(isError = true, color = colors.error)
                    .padding(horizontal = Spacing.xl),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(text = "@richmond", style = CeroTheme.type.title, color = colors.textPrimary)
            }
            FieldErrorText(stringResource(R.string.feedback_username_taken, "richmond.t"))
        }
    }
}

@Preview(widthDp = 438)
@Composable
private fun FeedbackDarkPreview() {
    CeroTheme(darkTheme = true) { FeedbackGallery() }
}

@Preview(widthDp = 438)
@Composable
private fun FeedbackLightPreview() {
    CeroTheme(darkTheme = false) { FeedbackGallery() }
}
