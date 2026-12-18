package app.pixelpigeon.core

/**
 * A repair code is the XOR of a pseudo-random half of all pieces. Whatever the receiver is missing,
 * almost any new repair code tells it something, so it never waits for one particular code.
 * Both phones derive the same selection from the seed.
 */
internal object Fountain {
    /** Bit i of the result says whether piece i is part of repair code [seed]. */
    fun mask(seed: Int, pieces: Int): LongArray {
        var state = seed.toLong()
        val mask = LongArray((pieces + 63) / 64) {
            // SplitMix64
            state -= 7046029254386353131L
            var z = state
            z = (z xor (z ushr 30)) * -4658895280553007687L
            z = (z xor (z ushr 27)) * -7723592293110705685L
            z xor (z ushr 31)
        }
        if (pieces % 64 != 0) mask[mask.lastIndex] = mask[mask.lastIndex] and ((1L shl (pieces % 64)) - 1)
        if (mask.all { it == 0L }) mask[0] = 1L
        return mask
    }

    fun xorInto(target: ByteArray, source: ByteArray) {
        for (i in source.indices) target[i] = (target[i].toInt() xor source[i].toInt()).toByte()
    }

    fun lowestBit(mask: LongArray): Int {
        for (w in mask.indices) if (mask[w] != 0L) return w * 64 + java.lang.Long.numberOfTrailingZeros(mask[w])
        return -1
    }
}
