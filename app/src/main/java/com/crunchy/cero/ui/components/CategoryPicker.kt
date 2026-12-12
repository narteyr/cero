package com.crunchy.cero.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.crunchy.cero.R
import com.crunchy.cero.ui.category.ExpenseCategory
import com.crunchy.cero.ui.theme.CeroTheme
import com.crunchy.cero.ui.theme.Spacing

@Composable
fun CategoryChip(
    category: ExpenseCategory,
    showSuggestedHint: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CeroTheme.colors
    val label = stringResource(category.label)
    val description = stringResource(R.string.category_cd_chip, label)
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(colors.surface)
                .border(1.dp, colors.border, CircleShape)
                .clickable(onClick = onClick)
                .semantics { contentDescription = description }
                .padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Crossfade(targetState = category, label = "category") { shown ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CategoryTile(category = shown, size = 28.dp)
                    Text(text = stringResource(shown.label), style = CeroTheme.type.body, color = colors.textPrimary)
                }
            }
            CeroIcon(icon = R.drawable.ic_addcost_chevron_down, size = 16.dp, tint = colors.textSecondary)
        }
        AnimatedVisibility(visible = showSuggestedHint, enter = fadeIn(), exit = fadeOut()) {
            Text(
                text = stringResource(R.string.category_suggested),
                style = CeroTheme.type.caption,
                color = colors.textMuted,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryPickerSheet(
    selected: ExpenseCategory,
    onSelect: (ExpenseCategory) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = CeroTheme.colors
    val rows = ExpenseCategory.entries.chunked(4)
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
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            Text(
                text = stringResource(R.string.category_picker_title),
                style = CeroTheme.type.body,
                color = colors.textPrimary,
            )
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (row.size == 4) Arrangement.SpaceBetween else Arrangement.Center,
                ) {
                    row.forEach { category ->
                        CategoryOption(
                            category = category,
                            isSelected = category == selected,
                            onClick = { onSelect(category) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryOption(category: ExpenseCategory, isSelected: Boolean, onClick: () -> Unit) {
    val colors = CeroTheme.colors
    val ringShape = RoundedCornerShape(24.dp)
    Column(
        modifier = Modifier
            .width(76.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .then(if (isSelected) Modifier.border(2.dp, colors.accent, ringShape) else Modifier)
                .padding(4.dp),
            contentAlignment = Alignment.Center,
        ) {
            CategoryTile(category = category, size = 64.dp)
        }
        Text(
            text = stringResource(category.label),
            style = CeroTheme.type.secondary,
            color = if (isSelected) colors.textPrimary else colors.textSecondary,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}
