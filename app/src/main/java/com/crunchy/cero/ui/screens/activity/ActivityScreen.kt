package com.crunchy.cero.ui.screens.activity

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.crunchy.cero.R
import com.crunchy.cero.ui.category.ExpenseCategory
import com.crunchy.cero.ui.components.Avatar
import com.crunchy.cero.ui.components.AvatarAnimal
import com.crunchy.cero.ui.components.UserAvatar
import com.crunchy.cero.ui.components.CategoryTile
import com.crunchy.cero.ui.components.CeroTab
import com.crunchy.cero.ui.components.CeroTabBar
import com.crunchy.cero.ui.components.ListRow
import com.crunchy.cero.ui.components.ReceiptScanIllustration
import com.crunchy.cero.ui.components.SectionHeader
import com.crunchy.cero.ui.components.SpotCard
import com.crunchy.cero.ui.components.formatCents
import com.crunchy.cero.ui.theme.CeroTheme
import com.crunchy.cero.ui.theme.Sizes
import com.crunchy.cero.ui.theme.Spacing
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Date
import java.util.Locale

@Composable
fun ActivityScreen(
    modifier: Modifier = Modifier,
    viewModel: ActivityScreenViewModel = hiltViewModel(),
    onOpenEntry: (ActivityEntry) -> Unit = {},
    onHome: () -> Unit = {},
    onFriends: () -> Unit = {},
    onAddCost: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    DisposableEffect(viewModel) {
        onDispose { viewModel.markSeen() }
    }
    ActivityContent(
        state = state,
        modifier = modifier,
        onOpenEntry = onOpenEntry,
        onHome = onHome,
        onFriends = onFriends,
        onAddCost = onAddCost,
    )
}

@Composable
fun ActivityContent(
    state: ActivityUiState,
    modifier: Modifier = Modifier,
    onOpenEntry: (ActivityEntry) -> Unit = {},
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
        if (state.isEmpty) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ReceiptScanIllustration()
                Text(
                    text = stringResource(R.string.no_activity_yet),
                    style = CeroTheme.type.body,
                    color = CeroTheme.colors.textPrimary,
                )
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(horizontal = Spacing.screenMargin),
        ) {
            item(key = "title") {
                Text(
                    text = stringResource(R.string.activity_title),
                    style = CeroTheme.type.title,
                    color = colors.textPrimary,
                    modifier = Modifier.padding(top = Spacing.lg, bottom = Spacing.sm),
                )
            }
            state.sections.forEach { section ->
                item(key = "header-${section.day}") {
                    SectionHeader(
                        title = dayLabel(section.day),
                        modifier = Modifier
                            .padding(top = Spacing.md)
                            .height(34.dp),
                    )
                }
                items(section.entries, key = { "${section.day}-${it.id}" }) { entry ->
                    when (entry) {
                        is ActivityEntry.Expense -> ExpenseActivityRow(entry, onClick = { onOpenEntry(entry) })
                        is ActivityEntry.Payment -> PaymentActivityRow(entry, onClick = { onOpenEntry(entry) })
                    }
                }
            }
            item(key = "clearance") {
                Spacer(Modifier.height(TabBarClearance + Spacing.xxl))
            }
        }
        CeroTabBar(
            selected = CeroTab.Activity,
            onSelect = { tab ->
                when (tab) {
                    CeroTab.Home -> onHome()
                    CeroTab.Friends -> onFriends()
                    CeroTab.Activity -> Unit
                }
            },
            onAdd = onAddCost,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun ExpenseActivityRow(entry: ActivityEntry.Expense, onClick: () -> Unit) {
    val colors = CeroTheme.colors
    val deleted = entry.change == ActivityChange.Deleted
    val action = when (entry.change) {
        ActivityChange.Added -> if (entry.paidBy.isYou) {
            stringResource(R.string.activity_you_paid)
        } else {
            stringResource(R.string.activity_member_paid, entry.paidBy.name)
        }
        ActivityChange.Updated -> stringResource(R.string.activity_edited)
        ActivityChange.Deleted -> stringResource(R.string.activity_deleted)
    }
    val share = when {
        deleted -> stringResource(R.string.activity_removed)
        entry.yourShareCents > 0 -> stringResource(R.string.group_you_lent, formatCents(entry.yourShareCents, entry.currency))
        entry.yourShareCents < 0 -> stringResource(R.string.group_you_owe_amount, formatCents(-entry.yourShareCents, entry.currency))
        else -> stringResource(R.string.group_not_involved)
    }
    val decoration = if (deleted) TextDecoration.LineThrough else TextDecoration.None
    ListRow(
        height = 68.dp,
        onClick = onClick,
        modifier = Modifier.alpha(if (deleted) DELETED_ALPHA else 1f),
        leading = { CategoryTile(category = entry.category) },
        trailing = {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = formatCents(entry.totalCents, entry.currency),
                    style = CeroTheme.type.rowAmount.copy(fontSize = 17.sp, lineHeight = 22.sp),
                    color = colors.textPrimary,
                    textDecoration = decoration,
                )
                Text(
                    text = share,
                    style = CeroTheme.type.secondary.copy(fontSize = 12.sp, lineHeight = 16.sp),
                    color = colors.textSecondary,
                )
            }
        },
    ) {
        EntryText(
            title = entry.title,
            subtitle = subtitle(action, entry),
            decoration = decoration,
        )
    }
}

@Composable
private fun PaymentActivityRow(entry: ActivityEntry.Payment, onClick: () -> Unit) {
    val colors = CeroTheme.colors
    val deleted = entry.change == ActivityChange.Deleted
    val title = when {
        entry.to.isYou -> stringResource(R.string.activity_paid_you, entry.from.name)
        entry.from.isYou -> stringResource(R.string.activity_you_paid_member, entry.to.name)
        else -> stringResource(R.string.activity_member_paid_member, entry.from.name, entry.to.name)
    }
    val action = when (entry.change) {
        ActivityChange.Added -> null
        ActivityChange.Updated -> stringResource(R.string.activity_edited)
        ActivityChange.Deleted -> stringResource(R.string.activity_deleted)
    }
    val decoration = if (deleted) TextDecoration.LineThrough else TextDecoration.None
    ListRow(
        height = 60.dp,
        onClick = onClick,
        modifier = Modifier.alpha(if (deleted) DELETED_ALPHA else 1f),
        leading = { Avatar(animal = entry.from.avatar, size = Sizes.avatarList) },
        trailing = {
            Text(
                text = formatCents(entry.amountCents, entry.currency),
                style = CeroTheme.type.body,
                color = if (entry.to.isYou && !deleted) colors.accentText else colors.textPrimary,
                textDecoration = decoration,
            )
        },
    ) {
        EntryText(title = title, subtitle = subtitle(action, entry), decoration = decoration)
    }
}

@Composable
private fun EntryText(title: String, subtitle: String, decoration: TextDecoration) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = title,
            style = CeroTheme.type.body,
            color = CeroTheme.colors.textPrimary,
            textDecoration = decoration,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = subtitle,
            style = CeroTheme.type.secondary,
            color = CeroTheme.colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun subtitle(action: String?, entry: ActivityEntry): String {
    val time = DateFormat.getTimeFormat(LocalContext.current).format(Date(entry.at))
    return listOfNotNull(action, entry.groupName, time).joinToString(SEPARATOR)
}

@Composable
private fun dayLabel(day: ActivityDay): String = when (day) {
    ActivityDay.New -> stringResource(R.string.activity_new)
    ActivityDay.Today -> stringResource(R.string.activity_today)
    ActivityDay.Yesterday -> stringResource(R.string.activity_yesterday)
    is ActivityDay.On -> {
        val formatter = if (day.date.year == LocalDate.now().year) {
            DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault())
        } else {
            DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.getDefault())
        }
        day.date.format(formatter)
    }
}

private const val SEPARATOR = " · "
private const val DELETED_ALPHA = 0.55f
private val TabBarClearance = 90.dp

private val PreviewYou = ActivityPerson("me", "You", UserAvatar(AvatarAnimal.Fox), isYou = true)
private val PreviewAma = ActivityPerson("ama", "Ama", UserAvatar(AvatarAnimal.Fox), isYou = false)
private val PreviewNow = System.currentTimeMillis()

private val SampleActivityUiState = ActivityUiState(
    isLoading = false,
    sections = listOf(
        ActivitySection(
            ActivityDay.New,
            listOf(
                ActivityEntry.Expense(
                    "e1", "g", "Lisbon trip", "EUR", ActivityChange.Added, PreviewNow,
                    title = "Dinner at Ramiro", category = ExpenseCategory.General, paidBy = PreviewAma,
                    totalCents = 14_400, yourShareCents = -4_800,
                ),
            ),
        ),
        ActivitySection(
            ActivityDay.Today,
            listOf(
                ActivityEntry.Payment(
                    "p1", "g", "Lisbon trip", "EUR", ActivityChange.Added, PreviewNow - 3_600_000,
                    from = PreviewYou, to = PreviewAma, amountCents = 2_000,
                ),
                ActivityEntry.Expense(
                    "e2", "g", "Lisbon trip", "EUR", ActivityChange.Deleted, PreviewNow - 7_200_000,
                    title = "Airport taxi", category = ExpenseCategory.General, paidBy = PreviewYou,
                    totalCents = 3_600, yourShareCents = 2_400,
                ),
            ),
        ),
    ),
)

@Preview(showBackground = true, backgroundColor = 0xFF1A1B1A, widthDp = 390, heightDp = 844)
@Composable
private fun ActivityDarkPreview() {
    CeroTheme(darkTheme = true) { ActivityContent(state = SampleActivityUiState) }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun ActivityEmptyPreview() {
    CeroTheme(darkTheme = false) { ActivityContent(state = ActivityUiState(isLoading = false)) }
}
