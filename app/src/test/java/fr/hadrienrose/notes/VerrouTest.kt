package fr.hadrienrose.notes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VerrouTest {
    @Test fun ceQuiSeSigne() {
        assertEquals("prisme-verrou|notes|abcDEF_-0123456789", Verrou.texte("abcDEF_-0123456789"))
        assertTrue(Verrou.defiOk("abcDEF_-0123456789"))
        for (d in listOf(null, "", "court", "abcDEF_-0123|456789", "abcDEF 0123456789", "a".repeat(201), "abcDEF_-0123456789\n")) assertFalse(Verrou.defiOk(d))
    }
    @Test fun laPageDuVerrou() {
        assertTrue(Rules.canNavigate("https", "chat.hadrien-rose.com", "/verrou"))
        assertFalse(Rules.canNavigate("https", "chat.hadrien-rose.com", "/verrou/../mails"))
        assertFalse(Rules.canNavigate("https", "chat.hadrien-rose.com", "/"))
    }
}
