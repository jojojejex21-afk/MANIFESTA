package com.manifesta.app.data.journal

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class JournalRepositoryTest {
    private val dao = FakeJournalDao()
    private val repo = JournalRepository(dao, FakeCipher(), UnconfinedTestDispatcher())

    @Test
    fun entriesAreReturnedDecryptedNewestFirst() = runTest {
        repo.add(JournalType.MANIFESTATION, "Old", "first body", now = 1L)
        repo.add(JournalType.MANIFESTATION, "New", "second body", now = 2L)
        val list = repo.observe(JournalType.MANIFESTATION).first()
        assertEquals(listOf("New", "Old"), list.map { it.title })
        assertEquals("second body", list.first().body)
    }

    @Test
    fun storedValuesAreNotPlainText() = runTest {
        repo.add(JournalType.GRATITUDE, "Secret title", "Secret body", now = 1L)
        val raw = dao.raw.single()
        assertNotEquals("Secret title", raw.titleCipher)
        assertNotEquals("Secret body", raw.bodyCipher)
    }

    @Test
    fun updateChangesContentAndKeepsCreatedAt() = runTest {
        val id = repo.add(JournalType.SCRIPTING, "A", "B", now = 10L)
        repo.update(id, "A2", "B2", now = 20L)
        val entry = repo.get(id)!!
        assertEquals("A2", entry.title)
        assertEquals("B2", entry.body)
        assertEquals(10L, entry.createdAt)
        assertEquals(20L, entry.updatedAt)
    }

    @Test
    fun deleteRemovesEntry() = runTest {
        val id = repo.add(JournalType.MANIFESTATION, "A", "B", now = 1L)
        repo.delete(id)
        assertNull(repo.get(id))
        assertTrue(repo.observe(JournalType.MANIFESTATION).first().isEmpty())
    }

    @Test
    fun typesAreSeparated() = runTest {
        repo.add(JournalType.MANIFESTATION, "M", "x", now = 1L)
        repo.add(JournalType.GRATITUDE, "G", "y", now = 2L)
        assertEquals(listOf("G"), repo.observe(JournalType.GRATITUDE).first().map { it.title })
    }
}
