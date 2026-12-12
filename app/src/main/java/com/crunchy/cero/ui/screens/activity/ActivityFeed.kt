package com.crunchy.cero.ui.screens.activity

import com.crunchy.cero.data.local.dao.ActivityRow
import com.crunchy.cero.ui.category.ExpenseCategory
import com.crunchy.cero.ui.category.KeywordClassifier
import com.crunchy.cero.ui.components.AvatarAnimal
import com.crunchy.cero.ui.components.UserAvatar
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class ActivityPerson(
    val id: String,
    val name: String,
    val avatar: UserAvatar,
    val isYou: Boolean,
)

enum class ActivityChange { Added, Updated, Deleted }

sealed interface ActivityEntry {
    val id: String
    val groupId: String
    val groupName: String?
    val currency: String
    val change: ActivityChange
    val at: Long
    val actor: ActivityPerson

    data class Expense(
        override val id: String,
        override val groupId: String,
        override val groupName: String?,
        override val currency: String,
        override val change: ActivityChange,
        override val at: Long,
        val title: String,
        val category: ExpenseCategory,
        val paidBy: ActivityPerson,
        val totalCents: Long,
        val yourShareCents: Long,
    ) : ActivityEntry {
        override val actor: ActivityPerson get() = paidBy
    }

    data class Payment(
        override val id: String,
        override val groupId: String,
        override val groupName: String?,
        override val currency: String,
        override val change: ActivityChange,
        override val at: Long,
        val from: ActivityPerson,
        val to: ActivityPerson,
        val amountCents: Long,
    ) : ActivityEntry {
        override val actor: ActivityPerson get() = from
    }
}

sealed interface ActivityDay {
    data object New : ActivityDay
    data object Today : ActivityDay
    data object Yesterday : ActivityDay
    data class On(val date: LocalDate) : ActivityDay
}

data class ActivitySection(val day: ActivityDay, val entries: List<ActivityEntry>)

object ActivityFeed {

    const val EDIT_GRACE_MILLIS = 60_000L

    fun change(row: ActivityRow): ActivityChange = when {
        row.isDeleted -> ActivityChange.Deleted
        row.updatedAt - row.createdAt > EDIT_GRACE_MILLIS -> ActivityChange.Updated
        else -> ActivityChange.Added
    }

    fun entry(row: ActivityRow, people: Map<String, ActivityPerson>, storedCategory: ExpenseCategory?): ActivityEntry? {
        val change = change(row)
        val at = if (change == ActivityChange.Added) row.createdAt else row.updatedAt
        val payer = people[row.paidBy] ?: return null
        val groupName = row.groupName.takeUnless { row.isDirect }
        if (row.isSettlement) {
            val payee = row.counterpartId?.let { people[it] } ?: return null
            return ActivityEntry.Payment(
                id = row.id,
                groupId = row.groupId,
                groupName = groupName,
                currency = row.currency,
                change = change,
                at = at,
                from = payer,
                to = payee,
                amountCents = row.amountCents,
            )
        }
        val iPaid = if (payer.isYou) row.amountCents else 0L
        return ActivityEntry.Expense(
            id = row.id,
            groupId = row.groupId,
            groupName = groupName,
            currency = row.currency,
            change = change,
            at = at,
            title = row.description,
            category = storedCategory ?: KeywordClassifier.classify(row.description),
            paidBy = payer,
            totalCents = row.amountCents,
            yourShareCents = iPaid - row.myShareCents,
        )
    }

    fun isNew(entry: ActivityEntry, seenBefore: Long): Boolean = entry.at > seenBefore && !entry.actor.isYou

    fun sections(
        entries: List<ActivityEntry>,
        seenBefore: Long,
        today: LocalDate,
        zone: ZoneId,
    ): List<ActivitySection> {
        val sorted = entries.sortedByDescending { it.at }
        val (fresh, older) = sorted.partition { isNew(it, seenBefore) }
        val byDay = older.groupBy { entry ->
            when (val date = Instant.ofEpochMilli(entry.at).atZone(zone).toLocalDate()) {
                today -> ActivityDay.Today
                today.minusDays(1) -> ActivityDay.Yesterday
                else -> ActivityDay.On(date)
            }
        }.map { (day, dayEntries) -> ActivitySection(day, dayEntries) }
        return if (fresh.isEmpty()) byDay else listOf(ActivitySection(ActivityDay.New, fresh)) + byDay
    }
}
