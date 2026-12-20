package fr.hadrienrose.notes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RulesTest {
    @Test fun navigation() {
        assertTrue(Rules.canNavigate("https", "notes.hadrien-rose.com", "/"))
        assertTrue(Rules.canNavigate("https", "notes.hadrien-rose.com", "/partager"))
        assertTrue(Rules.canNavigate("https", "NOTES.hadrien-rose.com", ""))
        assertTrue(Rules.canNavigate("https", "equipe.cloudflareaccess.com", "/cdn-cgi/access/login"))
        assertFalse(Rules.canNavigate("http", "notes.hadrien-rose.com", "/"))
        assertFalse(Rules.canNavigate("https", "chat.hadrien-rose.com", "/"))
        // l'onglet Dossiers : Point dossiers de Prisme et le retour de son login, rien d'autre de Prisme
        assertTrue(Rules.canNavigate("https", "chat.hadrien-rose.com", "/point"))
        assertTrue(Rules.canNavigate("https", "chat.hadrien-rose.com", "/point/"))
        assertTrue(Rules.canNavigate("https", "chat.hadrien-rose.com", "/cdn-cgi/access/authorized"))
        assertFalse(Rules.canNavigate("https", "chat.hadrien-rose.com", "/c/123"))
        assertFalse(Rules.canNavigate("https", "chat.hadrien-rose.com", "/pointx"))
        assertFalse(Rules.canNavigate("https", "chat.hadrien-rose.com", "/point/../mails"))
        assertFalse(Rules.canNavigate("http", "chat.hadrien-rose.com", "/point"))
        assertFalse(Rules.canNavigate("https", "chat.hadrien-rose.com.evil.com", "/point"))
        assertFalse(Rules.canNavigate("https", "notes.hadrien-rose.com.evil.com", "/"))
        assertFalse(Rules.canNavigate("https", "evilcloudflareaccess.com", "/"))
        assertFalse(Rules.canNavigate("https", "notes.hadrien-rose.com", "/a/../b"))
        assertFalse(Rules.canNavigate("https", "notes.hadrien-rose.com", "/a/%2e%2e/b"))
    }

    @Test fun chargement() {
        assertTrue(Rules.canLoad("notes.hadrien-rose.com", "https", "notes.hadrien-rose.com", "/api/sync"))
        assertFalse(Rules.canLoad("notes.hadrien-rose.com", "https", "fonts.googleapis.com", "/css"))
        assertTrue(Rules.canLoad("notes.hadrien-rose.com", "https", "chat.hadrien-rose.com", "/api/point"))
        assertTrue(Rules.canLoad("chat.hadrien-rose.com", "https", "chat.hadrien-rose.com", "/api/point"))
        assertFalse(Rules.canLoad("notes.hadrien-rose.com", "https", "chat.hadrien-rose.com", "/a/../b"))
        assertFalse(Rules.canLoad("evil.com", "https", "chat.hadrien-rose.com", "/api/point"))
        assertTrue(Rules.canGoBackOn("notes.hadrien-rose.com"))
        assertTrue(Rules.canGoBackOn("chat.hadrien-rose.com"))
        assertFalse(Rules.canGoBackOn("x.cloudflareaccess.com"))
        assertTrue(Rules.canLoad("x.cloudflareaccess.com", "https", "challenges.cloudflare.com", "/x.js"))
        assertFalse(Rules.canLoad("notes.hadrien-rose.com", "http", "notes.hadrien-rose.com", "/"))
    }

    @Test fun partageTexte() {
        assertEquals("https://n/partager", Rules.shareUrl("https://n", null, "  "))
        assertEquals("https://n/partager?title=Un%20titre&text=a%26b%3Dc", Rules.shareUrl("https://n", "Un titre", "a&b=c"))
        assertEquals("https://n/partager?text=x%0Ay", Rules.shareUrl("https://n", "", "x\r\ny"))
    }

    @Test fun partagePhotos() {
        assertEquals("image/jpeg", Rules.shareMime("IMAGE/JPEG; q=1"))
        assertNull(Rules.shareMime("application/pdf"))
        assertNull(Rules.shareMime(null))
        assertEquals("IMG_1.jpg", Rules.shareName("/storage/IMG_1.jpg", 0, "image/jpeg"))
        assertEquals("photo-2.png", Rules.shareName("..", 1, "image/png"))
        assertEquals("a_b.jpg", Rules.shareName("a<b.jpg", 0, "image/jpeg"))
    }

    @Test fun telechargement() {
        assertEquals("note.md", Rules.downloadName("../../note.md"))
        assertEquals("a_b.md", Rules.downloadName("a:b.md"))
        assertEquals("notes", Rules.downloadName(""))
        assertEquals("cache", Rules.downloadName(".cache"))
    }

    @Test fun versions() {
        assertTrue(Rules.isNewer(102, 101))
        assertFalse(Rules.isNewer(101, 101))
        assertTrue(Rules.shouldPrompt(102, 101, 0, 0, 1000))
        assertFalse(Rules.shouldPrompt(102, 101, 102, 1000, 2000))
        assertTrue(Rules.isReleaseApk("https://github.com/hadrien-rose/notes-android/releases/download/v1.0.3/notes-1.0.3.apk"))
        assertFalse(Rules.isReleaseApk("https://github.com/hadrien-rose/apprendre-android/releases/download/v1/a.apk"))
        assertFalse(Rules.isReleaseApk("https://github.com/hadrien-rose/notes-android/releases/download/../x.apk"))
    }

    @Test fun fichiers() {
        assertEquals("image/*", Rules.pickerMime(Rules.acceptList(arrayOf("image/*"))))
        assertEquals("*/*", Rules.pickerMime(Rules.acceptList(arrayOf(".zip,.json"))))
        assertTrue(Rules.acceptsImages(emptyList()))
    }

    @org.junit.Test
    fun swipeSurPointDossiers() {
        assertEquals(1, Rules.swipeDir(300f, -160f, 10f, 200, 412f))     // doigt vers la gauche → onglet de droite
        assertEquals(-1, Rules.swipeDir(100f, 160f, 10f, 200, 412f))     // vers la droite → onglet de gauche
        assertEquals(0, Rules.swipeDir(300f, -50f, 0f, 200, 412f))       // trop court
        assertEquals(0, Rules.swipeDir(300f, -160f, 100f, 200, 412f))    // trop en biais (défilement)
        assertEquals(0, Rules.swipeDir(300f, -160f, 0f, 900, 412f))      // trop lent
        assertEquals(0, Rules.swipeDir(10f, 160f, 0f, 200, 412f))        // depuis le bord (Retour d'Android)
        assertEquals(0, Rules.swipeDir(400f, -160f, 0f, 200, 412f))
    }
}
