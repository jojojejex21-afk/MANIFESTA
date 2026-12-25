package com.manifesta.app.data.affirmation

import com.manifesta.app.data.journal.FakeFavoriteDao
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AffirmationRulesTest {
    @Test
    fun idsAreStableAndParseBack() {
        assertEquals("aff_01", AffirmationRules.idFor(0))
        assertEquals("aff_30", AffirmationRules.idFor(29))
        assertEquals(29, AffirmationRules.indexOfId("aff_30"))
        assertNull(AffirmationRules.indexOfId("bogus"))
        assertNull(AffirmationRules.indexOfId("aff_00"))
    }

    @Test
    fun dailyIndexWrapsAndOffsetShifts() {
        assertEquals(0, AffirmationRules.indexFor(30, 0, 30))
        assertEquals(1, AffirmationRules.indexFor(30, 1, 30))
        assertEquals(29, AffirmationRules.indexFor(29, 0, 30))
        assertEquals(29, AffirmationRules.indexFor(0, -1, 30))
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class AffirmationRepositoryTest {
    private val repo = AffirmationRepository(FakeFavoriteDao(), UnconfinedTestDispatcher())

    @Test
    fun toggleAddsThenRemoves() = runTest {
        repo.toggle("aff_01", now = 1)
        assertEquals(listOf("aff_01"), repo.favorites.first())
        repo.toggle("aff_01", now = 2)
        assertTrue(repo.favorites.first().isEmpty())
    }

    @Test
    fun newestFavoriteComesFirst() = runTest {
        repo.toggle("aff_01", now = 1)
        repo.toggle("aff_05", now = 2)
        assertEquals(listOf("aff_05", "aff_01"), repo.favorites.first())
    }
}
