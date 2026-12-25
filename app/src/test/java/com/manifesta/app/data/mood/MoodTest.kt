package com.manifesta.app.data.mood

import com.manifesta.app.data.journal.FakeCipher
import com.manifesta.app.data.journal.FakeMoodDao
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset

private const val DAY_MS = 86_400_000L

class MoodRulesTest {
    private val utc = ZoneOffset.UTC

    @Test
    fun dayOfUsesTheGivenZone() {
        assertEquals(1L, MoodRules.dayOf(DAY_MS + 1_000, utc))
        assertEquals(0L, MoodRules.dayOf(DAY_MS - 1, utc))
    }

    @Test
    fun lastSevenDaysAveragesPerDayAndLeavesGapsNull() {
        val entries = listOf(
            MoodEntry(1, 5, "", 10 * DAY_MS + 1),
            MoodEntry(2, 3, "", 10 * DAY_MS + 2),
            MoodEntry(3, 2, "", 8 * DAY_MS)
        )
        val week = MoodRules.lastSevenDays(entries, today = 10, zone = utc)
        assertEquals(7, week.size)
        assertEquals(4L, week.first().dayEpoch)
        assertEquals(4f, week.last().average!!, 0.001f)
        assertEquals(2f, week[4].average!!, 0.001f)
        assertNull(week[5].average)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class MoodRepositoryTest {
    private val dao = FakeMoodDao()
    private val repo = MoodRepository(dao, FakeCipher(), UnconfinedTestDispatcher())

    @Test
    fun noteIsStoredEncryptedAndReadBackDecrypted() = runTest {
        repo.add(4, "Slept well", now = 1L)
        assertNotEquals("Slept well", dao.raw.single().noteCipher)
        assertEquals("Slept well", repo.observeRecent().first().single().note)
    }

    @Test
    fun levelIsClampedToOneThroughFive() = runTest {
        repo.add(9, "", now = 1L)
        repo.add(0, "", now = 2L)
        assertEquals(listOf(1, 5), repo.observeRecent().first().map { it.level })
    }

    @Test
    fun newestEntryComesFirstAndDeleteRemoves() = runTest {
        val first = repo.add(3, "a", now = 1L)
        repo.add(4, "b", now = 2L)
        assertEquals(listOf("b", "a"), repo.observeRecent().first().map { it.note })
        repo.delete(first)
        assertTrue(repo.observeRecent().first().none { it.id == first })
    }
}
