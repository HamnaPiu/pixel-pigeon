package app.pixelpigeon.core

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SecurityTest {
    @Test fun aLockedTransferRevealsNothingAboutTheFile() {
        val data = "account 12345".repeat(50).toByteArray()
        val t = Sender.prepare("medical-report.pdf", "application/pdf", data, passphrase = "correct horse".toCharArray())
        val m = t.manifest
        assertEquals(listOf("", "", "", "none"), listOf(m.name, m.mime, m.sha256, m.comp))
        assertEquals(0, m.size)

        val a = Assembler()
        repeat(t.loopLength) { a.offer(t.frameAt(it)) }
        val result = a.finish("correct horse".toCharArray()) as Outcome.Verified
        assertEquals("medical-report.pdf", result.name)
        assertEquals("application/pdf", result.mime)
        assertArrayEquals(data, result.bytes)
    }

    @Test fun aLockedFileAtTheSizeLimitIsStillAccepted() {
        val data = Random(1).nextBytes(Protocol.MAX_FILE_BYTES)
        val name = "ن".repeat(Protocol.MAX_NAME_LENGTH)
        val t = Sender.prepare(name, "x".repeat(100), data, Protocol.MAX_CHUNK_SIZE, "long enough".toCharArray())
        assertTrue(Frames.decode(t.manifestFrame) != null)
    }

    @Test fun appsAndScriptsAreFlagged() {
        for (name in listOf("game.apk", "Setup.EXE", "run.sh", "x.pdf.apk")) assertTrue(name, isRiskyFile(name, "x/y"))
        assertTrue(isRiskyFile("file", "application/vnd.android.package-archive"))
        for (name in listOf("photo.jpg", "notes.txt", "apk", "apk-list.pdf")) assertFalse(name, isRiskyFile(name, "x/y"))
    }

    @Test fun textDirectionTricksCannotDisguiseAName() {
        // U+202E would make "gpj.apk" display as "kpa.jpg".
        assertEquals("photo_gpj.apk", safeFileName("photo_\u202Egpj.apk"))
    }
}
