package com.manifesta.app.ui.journal

import com.manifesta.app.data.journal.JournalType
import com.manifesta.app.ui.navigation.Routes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class JournalRoutingTest {
    @Test
    fun featureIdsMapToJournalTypes() {
        assertEquals(JournalType.MANIFESTATION, journalTypeForFeature("journal"))
        assertEquals(JournalType.SCRIPTING, journalTypeForFeature("scripting"))
        assertEquals(JournalType.GRATITUDE, journalTypeForFeature("gratitude"))
    }

    @Test
    fun nonJournalFeaturesReturnNull() {
        assertNull(journalTypeForFeature("academy"))
        assertNull(journalTypeForFeature("breathing"))
    }

    @Test
    fun routesAreBuiltPerType() {
        assertEquals("journal/SCRIPTING", Routes.journalList(JournalType.SCRIPTING))
        assertEquals("journal/GRATITUDE/edit", Routes.journalEdit(JournalType.GRATITUDE))
        assertEquals("journal/GRATITUDE/edit?id=7", Routes.journalEdit(JournalType.GRATITUDE, 7L))
    }

    @Test
    fun unknownTypeArgumentFallsBackToManifestation() {
        assertEquals(JournalType.SCRIPTING, Routes.journalTypeFrom("SCRIPTING"))
        assertEquals(JournalType.MANIFESTATION, Routes.journalTypeFrom("bogus"))
        assertEquals(JournalType.MANIFESTATION, Routes.journalTypeFrom(null))
    }
}
