package app.pixelpigeon.core

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class FountainTest {
    private fun transfer(pieces: Int, seed: Int = 1) =
        Sender.prepare("f.bin", "x/y", Random(seed).nextBytes(pieces * 500 - 123), sid = "abcde")

    /** Plays the stream until the file is complete and returns how many codes were shown. */
    private fun play(t: Transfer, a: Assembler, from: Int = 0, caught: (Int) -> Boolean): Int {
        var position = from
        while (!a.isComplete) {
            assertTrue("stuck at ${a.received}", position - from < t.loopLength * 8)
            if (caught(position)) a.offer(t.frameAt(position))
            position++
        }
        return position - from
    }

    private fun assertFile(pieces: Int, a: Assembler) {
        val result = a.finish(null) as Outcome.Verified
        assertArrayEquals(Random(1).nextBytes(pieces * 500 - 123), result.bytes)
    }

    /** The case seen on real phones: 8 of 207 pieces never read, and the transfer never finished. */
    @Test fun codesThatNeverReadDoNotBlockTheTransfer() {
        val t = transfer(207)
        val a = Assembler()
        val unreadable = (0 until 8).map { t.dataFrame(it * 25) }.toSet()
        var position = 0
        while (!a.isComplete && position < t.loopLength * 2) {
            val frame = t.frameAt(position++)
            if (frame !in unreadable) a.offer(frame)
        }
        assertTrue("stuck at ${a.received}", a.isComplete)
        assertFile(207, a)
    }

    @Test fun missingFourInTenFinishesInAboutTwoAndAHalfPasses() {
        val t = transfer(400)
        val a = Assembler()
        val random = Random(5)
        val shown = play(t, a) { random.nextInt(10) < 6 }
        assertTrue("needed $shown codes", shown < t.loopLength * 2.6)
        assertFile(400, a)
    }

    @Test fun joiningAfterTheFirstPassStillWorks() {
        val t = transfer(100)
        val a = Assembler()
        val shown = play(t, a, from = t.loopLength * 3) { true }
        assertTrue("needed $shown codes", shown < 130)
        assertFile(100, a)
    }

    @Test fun filesTooBigToSolveStillRepeatTheirPieces() {
        val pieces = Protocol.MAX_SOLVABLE + 100
        val t = transfer(pieces)
        val a = Assembler()
        val random = Random(9)
        play(t, a) { random.nextInt(10) < 8 }
        assertFile(pieces, a)
    }

    @Test fun progressNeverGoesBackwards() {
        val t = transfer(60)
        val a = Assembler()
        val random = Random(2)
        var best = 0
        play(t, a) { position ->
            assertTrue(a.received >= best)
            best = a.received
            random.nextBoolean() || position % 9 == 0
        }
    }
}
