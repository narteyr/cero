package com.crunchy.cero.ui.screens.activity

import com.crunchy.cero.data.local.dao.ActivityRow
import com.crunchy.cero.ui.category.ExpenseCategory
import com.crunchy.cero.ui.components.AvatarAnimal
import com.crunchy.cero.ui.components.UserAvatar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class ActivityFeedTest {

    private val zone = ZoneOffset.UTC
    private val today = LocalDate.of(2026, 12, 12)
    private fun at(day: LocalDate, hour: Int) = day.atTime(hour, 0).toInstant(zone).toEpochMilli()

    private val me = ActivityPerson("me", "Richmond", UserAvatar(AvatarAnimal.Fox), isYou = true)
    private val ama = ActivityPerson("ama", "Ama", UserAvatar(AvatarAnimal.Fox), isYou = false)
    private val people = listOf(me, ama).associateBy { it.id }

    private fun row(
        id: String,
        paidBy: String,
        createdAt: Long,
        updatedAt: Long = createdAt,
        isDeleted: Boolean = false,
        isSettlement: Boolean = false,
        amountCents: Long = 6_000,
        myShareCents: Long = 1_500,
        counterpartId: String? = null,
        isDirect: Boolean = false,
    ) = ActivityRow(
        id = id, groupId = "g", groupName = "Trip", isDirect = isDirect, currency = "USD", description = "Dinner",
        amountCents = amountCents, paidBy = paidBy, isSettlement = isSettlement, category = null,
        createdAt = createdAt, updatedAt = updatedAt, isDeleted = isDeleted, myShareCents = myShareCents,
        counterpartId = counterpartId,
    )

    private fun entry(row: ActivityRow) = ActivityFeed.entry(row, people, ExpenseCategory.General)!!

    @Test
    fun expensePaidByOtherMeansYouOweYourShare() {
        val e = entry(row("e", paidBy = "ama", createdAt = at(today, 10))) as ActivityEntry.Expense
        assertEquals(-1_500L, e.yourShareCents)
        assertEquals(ActivityChange.Added, e.change)
    }

    @Test
    fun expensePaidByYouMeansYouLentTheRest() {
        val e = entry(row("e", paidBy = "me", createdAt = at(today, 10))) as ActivityEntry.Expense
        assertEquals(4_500L, e.yourShareCents)
    }

    @Test
    fun laterUpdateIsAnEditAndUsesUpdateTime() {
        val e = entry(row("e", paidBy = "ama", createdAt = at(today, 8), updatedAt = at(today, 11)))
        assertEquals(ActivityChange.Updated, e.change)
        assertEquals(at(today, 11), e.at)
    }

    @Test
    fun quickSaveAfterCreateIsStillAdded() {
        val created = at(today, 8)
        assertEquals(ActivityChange.Added, entry(row("e", paidBy = "ama", createdAt = created, updatedAt = created + 5_000)).change)
    }

    @Test
    fun deletedWinsOverEdited() {
        val e = entry(row("e", paidBy = "ama", createdAt = at(today, 8), updatedAt = at(today, 9), isDeleted = true))
        assertEquals(ActivityChange.Deleted, e.change)
    }

    @Test
    fun settlementBecomesPaymentToCounterpart() {
        val p = entry(row("p", paidBy = "ama", createdAt = at(today, 9), isSettlement = true, counterpartId = "me")) as ActivityEntry.Payment
        assertEquals("ama", p.from.id)
        assertTrue(p.to.isYou)
    }

    @Test
    fun unknownPayerIsSkipped() {
        assertNull(ActivityFeed.entry(row("e", paidBy = "stranger", createdAt = at(today, 9)), people, null))
    }

    @Test
    fun directGroupsHaveNoGroupName() {
        assertNull(entry(row("e", paidBy = "ama", createdAt = at(today, 9), isDirect = true)).groupName)
    }

    @Test
    fun sectionsPutOthersNewItemsFirstThenByDay() {
        val seen = at(today, 9)
        val entries = listOf(
            entry(row("newFromAma", paidBy = "ama", createdAt = at(today, 10))),
            entry(row("newFromMe", paidBy = "me", createdAt = at(today, 11))),
            entry(row("oldToday", paidBy = "ama", createdAt = at(today, 7))),
            entry(row("yesterday", paidBy = "ama", createdAt = at(today.minusDays(1), 20))),
            entry(row("older", paidBy = "ama", createdAt = at(today.minusDays(5), 12))),
        )
        val sections = ActivityFeed.sections(entries, seen, today, zone)
        assertEquals(
            listOf(ActivityDay.New, ActivityDay.Today, ActivityDay.Yesterday, ActivityDay.On(today.minusDays(5))),
            sections.map { it.day },
        )
        assertEquals(listOf("newFromAma"), sections[0].entries.map { it.id })
        assertEquals(listOf("newFromMe", "oldToday"), sections[1].entries.map { it.id })
    }
}
