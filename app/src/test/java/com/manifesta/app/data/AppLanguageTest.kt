package com.manifesta.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppLanguageTest {
    @Test
    fun nullOrUnknownFallsBackToSystem() {
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromStored(null))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromStored("bogus"))
    }

    @Test
    fun storedNamesAreRestored() {
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromStored("ENGLISH"))
        assertEquals(AppLanguage.INDONESIAN, AppLanguage.fromStored("INDONESIAN"))
    }

    @Test
    fun tagsMatchResourceFolders() {
        assertNull(AppLanguage.SYSTEM.tag)
        assertEquals("in", AppLanguage.INDONESIAN.tag)
        assertEquals("en", AppLanguage.ENGLISH.tag)
    }
}
