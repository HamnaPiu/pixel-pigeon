package app.pixelpigeon.core

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ProtocolTest {
    private fun bytes(n: Int, seed: Int = n) = Random(seed).nextBytes(n)

    private fun frames(t: Transfer) = (0 until t.loopLength).map(t::frameAt)

    private fun assemble(frames: Iterable<String>) = Assembler().also { a -> frames.forEach(a::offer) }

    private fun assertDelivers(expected: ByteArray, a: Assembler, passphrase: CharArray? = null) {
        assertTrue("incomplete", a.isComplete)
        val result = a.finish(passphrase)
        assertTrue("got $result", result is Outcome.Verified)
        assertArrayEquals(expected, (result as Outcome.Verified).bytes)
    }

    @Test fun roundTripAtBoundarySizes() {
        for (size in listOf(0, 1, 499, 500, 501, 50 * 1024, 1024 * 1024)) {
            val data = bytes(size)
            val t = Sender.prepare("f.bin", "application/octet-stream", data)
            assertDelivers(data, assemble(frames(t)))
        }
    }

    @Test fun shuffledDuplicatedAndManifestLast() {
        val data = bytes(20_000)
        val t = Sender.prepare("f.bin", "application/octet-stream", data)
        val (manifest, chunks) = frames(t).partition { it.startsWith("R1M.") }
        val a = assemble((chunks + chunks).shuffled(Random(7)) + manifest)
        assertDelivers(data, a)
    }

    @Test fun missedFramesArriveOnTheNextPass() {
        val data = bytes(30_000)
        val t = Sender.prepare("f.bin", "application/octet-stream", data)
        val rnd = Random(3)
        val a = assemble(frames(t).filter { rnd.nextInt(3) != 0 })
        assertTrue(!a.isComplete)
        frames(t).forEach(a::offer)
        assertDelivers(data, a)
    }

    @Test fun manifestIsFirstAndRepeatsEveryEightDataFrames() {
        val all = frames(Sender.prepare("f.bin", "x/y", bytes(500 * 20)))
        assertEquals(listOf(0, 9, 18), all.indices.filter { all[it].startsWith("R1M.") })
    }

    @Test fun aFlippedCharacterNeverYieldsAWrongFile() {
        val data = bytes(1200)
        val t = Sender.prepare("f.bin", "x/y", data)
        val good = frames(t)
        for (f in good.indices) {
            for (pos in good[f].indices step 7) {
                val bad = good[f].toCharArray()
                bad[pos] = if (bad[pos] == 'A') 'B' else 'A'
                val a = assemble(listOf(String(bad)) + good.filterIndexed { i, _ -> i != f } + good)
                if (!a.isComplete) continue
                when (val r = a.finish(null)) {
                    is Outcome.Verified -> assertArrayEquals(data, r.bytes)
                    else -> assertEquals(Outcome.Corrupt, r)
                }
            }
        }
    }

    @Test fun corruptAssemblyClearsPiecesSoRescanningRecovers() {
        val data = bytes(1200)
        val t = Sender.prepare("f.bin", "x/y", data, sid = "abcde")
        val a = Assembler()
        a.offer(t.manifestFrame)
        a.offer(Frames.encodeData("abcde", 0, ByteArray(500)))
        frames(t).forEach(a::offer)
        assertEquals(Outcome.Corrupt, a.finish(null))
        assertEquals(0, a.received)
        frames(t).forEach(a::offer)
        assertDelivers(data, a)
    }

    @Test fun otherSessionsAreIgnored() {
        val data = bytes(2000, 1)
        val mine = Sender.prepare("a", "x/y", data, sid = "aaaaa")
        val other = Sender.prepare("b", "x/y", bytes(2000, 2), sid = "bbbbb")
        val a = Assembler()
        a.offer(mine.manifestFrame)
        for (f in frames(other)) assertEquals(Offer.FOREIGN, a.offer(f))
        frames(mine).forEach(a::offer)
        assertDelivers(data, a)
    }

    @Test fun junkIsIgnored() {
        val a = Assembler()
        for (s in listOf("", "https://example.com", "R1D.", "R1D.abcde.x.AAAA", "R1D.abcde.-1.AAAA", "R1M.abcde.!!!", "R1M.abcde.e30")) {
            assertEquals(s, Offer.IGNORED, a.offer(s))
        }
        assertNull(a.sid)
    }

    @Test fun hostileManifestsAreRejected() {
        val base = Sender.prepare("a", "x/y", bytes(10)).manifest
        for (m in listOf(
            base.copy(size = Int.MAX_VALUE), base.copy(csize = -1), base.copy(chunks = 9),
            base.copy(chunkSize = 0), base.copy(comp = "lzma"), base.copy(enc = "aes-gcm"), base.copy(v = 2),
        )) {
            assertNull(Frames.decode(Frames.encodeManifest("aaaaa", m)))
        }
    }

    @Test fun passphraseRoundTripAndWrongPassphrase() {
        val data = "meet at the school gate".repeat(100).toByteArray()
        val t = Sender.prepare("n.txt", "text/plain", data, passphrase = "pigeon".toCharArray())
        assertEquals("aes-gcm", t.manifest.enc)
        val a = assemble(frames(t))
        assertEquals(Outcome.NeedsPassphrase, a.finish(null))
        assertEquals(Outcome.WrongPassphrase, a.finish("dove".toCharArray()))
        assertDelivers(data, a, "pigeon".toCharArray())
    }

    @Test fun compressionOnlyWhenItHelps() {
        assertEquals("gzip", Sender.prepare("t", "text/plain", ByteArray(5000)).manifest.comp)
        val alreadyPacked = Compression.gzip(bytes(5000))
        assertEquals("none", Sender.prepare("z", "application/zip", alreadyPacked).manifest.comp)
    }

    @Test fun fileNamesCannotEscapeTheirFolder() {
        val t = Sender.prepare("../../etc/pass\u0000wd", "x/y", bytes(1))
        val a = assemble(frames(t))
        assertEquals("passwd", (a.finish(null) as Outcome.Verified).name)
    }

    @Test fun estimateCountsManifestRepeats() {
        assertEquals(23, Sender.prepare("f", "x/y", bytes(500 * 20)).loopLength)
        assertEquals(23, loopLengthFor(500 * 20, 500))
    }
}
