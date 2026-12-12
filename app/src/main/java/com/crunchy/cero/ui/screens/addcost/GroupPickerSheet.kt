package com.crunchy.cero.ui.screens.addcost

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.crunchy.cero.R
import com.crunchy.cero.ui.components.Avatar
import com.crunchy.cero.ui.components.CeroIcon
import com.crunchy.cero.ui.components.ListRow
import com.crunchy.cero.ui.components.SectionHeader
import com.crunchy.cero.ui.components.TitleSubtitle
import com.crunchy.cero.ui.components.memberSummary
import com.crunchy.cero.ui.theme.CeroTheme
import com.crunchy.cero.ui.theme.Sizes
import com.crunchy.cero.ui.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupPickerSheet(
    options: List<GroupOption>,
    selectedGroupId: String?,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = CeroTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.background,
        contentColor = colors.textPrimary,
    ) {
        GroupPickerContent(
            options = options,
            selectedGroupId = selectedGroupId,
            onSelect = onSelect,
            modifier = Modifier.navigationBarsPadding(),
        )
    }
}

@Composable
private fun GroupPickerContent(
    options: List<GroupOption>,
    selectedGroupId: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CeroTheme.colors
    val groups = options.filter { !it.isFriend }
    val friends = options.filter { it.isFriend }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.screenMargin)
            .padding(bottom = Spacing.lg),
    ) {
        Text(
            text = stringResource(R.string.addcost_choose_group_title),
            style = CeroTheme.type.body,
            color = colors.textPrimary,
            modifier = Modifier.padding(bottom = Spacing.sm),
        )
        if (options.isEmpty()) {
            Text(
                text = stringResource(R.string.addcost_no_groups),
                style = CeroTheme.type.secondary,
                color = colors.textSecondary,
                modifier = Modifier.padding(top = Spacing.sm),
            )
        }
        if (groups.isNotEmpty()) {
            SectionHeader(title = stringResource(R.string.addcost_section_groups))
            groups.forEach { option ->
                GroupOptionRow(option = option, selected = option.groupId == selectedGroupId, onClick = { onSelect(option.groupId) })
            }
        }
        if (friends.isNotEmpty()) {
            SectionHeader(
                title = stringResource(R.string.addcost_section_friends),
                modifier = Modifier.padding(top = Spacing.md),
            )
            friends.forEach { option ->
                GroupOptionRow(option = option, selected = option.groupId == selectedGroupId, onClick = { onSelect(option.groupId) })
            }
        }
    }
}

@Composable
private fun GroupOptionRow(option: GroupOption, selected: Boolean, onClick: () -> Unit) {
    val colors = CeroTheme.colors
    ListRow(
        onClick = onClick,
        leading = {
            val avatar = option.friendAvatar
            if (avatar != null) {
                Avatar(animal = avatar, size = Sizes.avatarList)
            } else {
                Box(
                    modifier = Modifier
                        .size(Sizes.avatarList)
                        .clip(CircleShape)
                        .background(colors.surface),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = option.title.take(1).uppercase(),
                        style = CeroTheme.type.body,
                        color = colors.textPrimary,
                    )
                }
            }
        },
        trailing = {
            if (selected) CeroIcon(icon = R.drawable.ic_check, size = 18.dp, tint = colors.accent)
        },
    ) {
        TitleSubtitle(
            title = option.title,
            subtitle = if (option.isFriend) "@${option.title}" else memberSummary(option.memberNames),
        )
    }
}
