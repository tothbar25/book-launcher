package com.walhsys.foldduo

import kotlin.math.abs
import kotlin.math.max

/**
 * Standalone QR Code encoder: byte mode, UTF-8 payload,
 * error-correction level M, versions 1..40 auto-selected
 * (smallest that fits). No external dependencies.
 *
 * The returned matrix is indexed [row][column], true = dark
 * module, and does NOT include a quiet zone. Callers rendering
 * it must add a quiet zone of at least 4 light modules on every
 * side (and render dark-on-light) for scanners to read it.
 *
 * Maximum payload is 2331 UTF-8 bytes (version 40-M); longer
 * input returns null. Empty input encodes as a version 1 symbol
 * with a zero-length byte segment.
 *
 * No ECI segment is emitted: the payload bytes are UTF-8, which
 * is what mainstream scanners assume for byte-mode symbols
 * without an ECI designator.
 */
object QrCode {

    fun encode(text: String): Array<BooleanArray>? {
        val payload = text.toByteArray(Charsets.UTF_8)
        val version = (1..40).firstOrNull { v ->
            headerBits(v) + payload.size * 8 <= dataCodewords(v) * 8
        } ?: return null
        val codewords = finalCodewords(payload, version)

        val size = version * 4 + 17
        val modules = Array(size) { BooleanArray(size) }
        val function = Array(size) { BooleanArray(size) }
        drawFunctionPatterns(modules, function, version)
        placeData(modules, function, codewords)

        // Try every mask, keep the lowest penalty score
        // (ties go to the lowest mask number).
        var best: Array<BooleanArray>? = null
        var bestPenalty = Int.MAX_VALUE
        for (mask in 0..7) {
            val candidate = Array(size) { y -> modules[y].copyOf() }
            applyMask(candidate, function, mask)
            drawFormatBits(candidate, function, mask)
            val penalty = penaltyScore(candidate)
            if (penalty < bestPenalty) {
                bestPenalty = penalty
                best = candidate
            }
        }
        return best
    }

    // ---- Bit stream and codewords -------------------------------------

    private fun headerBits(version: Int): Int =
        4 + if (version <= 9) 8 else 16 // mode indicator + count indicator

    private fun dataCodewords(version: Int): Int {
        val spec = EC_BLOCKS_M[version - 1]
        var total = spec[1] * spec[2]
        if (spec.size > 3) total += spec[3] * spec[4]
        return total
    }

    /** Data codewords for [payload] at [version], padded to capacity. */
    private fun dataCodewords(payload: ByteArray, version: Int): IntArray {
        val capacityBits = dataCodewords(version) * 8
        val bits = ArrayList<Int>(capacityBits)
        fun append(value: Int, length: Int) {
            for (i in length - 1 downTo 0) bits.add((value ushr i) and 1)
        }
        append(0b0100, 4) // byte mode
        append(payload.size, if (version <= 9) 8 else 16)
        for (b in payload) append(b.toInt() and 0xFF, 8)
        // Terminator, pad to a byte boundary, then pad bytes.
        append(0, minOf(4, capacityBits - bits.size))
        append(0, (8 - bits.size % 8) % 8)
        var pad = 0xEC
        while (bits.size < capacityBits) {
            append(pad, 8)
            pad = pad xor 0xEC xor 0x11
        }
        return IntArray(bits.size / 8) { i ->
            var byte = 0
            for (j in 0..7) byte = (byte shl 1) or bits[i * 8 + j]
            byte
        }
    }

    /** Interleaved data + error-correction codewords. */
    private fun finalCodewords(payload: ByteArray, version: Int): IntArray {
        val spec = EC_BLOCKS_M[version - 1]
        val ecPerBlock = spec[0]
        val data = dataCodewords(payload, version)

        val blocks = ArrayList<IntArray>()
        var offset = 0
        var group = 1
        while (group < spec.size) {
            repeat(spec[group]) {
                blocks.add(data.copyOfRange(offset, offset + spec[group + 1]))
                offset += spec[group + 1]
            }
            group += 2
        }
        val ecBlocks = blocks.map { reedSolomon(it, ecPerBlock) }

        val result = ArrayList<Int>()
        val maxData = blocks.maxOf { it.size }
        for (i in 0 until maxData)
            for (block in blocks) if (i < block.size) result.add(block[i])
        for (i in 0 until ecPerBlock)
            for (block in ecBlocks) result.add(block[i])
        return result.toIntArray()
    }

    // ---- Reed-Solomon over GF(256), primitive polynomial 0x11D --------

    private fun gfMultiply(x: Int, y: Int): Int {
        var a = x
        var b = y
        var result = 0
        while (b != 0) {
            if (b and 1 != 0) result = result xor a
            b = b ushr 1
            a = a shl 1
            if (a and 0x100 != 0) a = a xor 0x11D
        }
        return result
    }

    private fun gfPower(base: Int, exponent: Int): Int {
        var result = 1
        repeat(exponent) { result = gfMultiply(result, base) }
        return result
    }

    /** Generator polynomial prod_{i=0}^{degree-1} (x - alpha^i),
     *  coefficients highest degree first, alpha = 2. */
    private fun rsGenerator(degree: Int): IntArray {
        var poly = intArrayOf(1)
        for (i in 0 until degree) {
            val root = gfPower(2, i)
            val next = IntArray(poly.size + 1)
            for (j in poly.indices) {
                next[j] = next[j] xor poly[j]
                next[j + 1] = next[j + 1] xor gfMultiply(poly[j], root)
            }
            poly = next
        }
        return poly
    }

    private fun reedSolomon(data: IntArray, ecLength: Int): IntArray {
        val generator = rsGenerator(ecLength)
        val message = IntArray(data.size + ecLength)
        data.copyInto(message)
        for (i in data.indices) {
            val coefficient = message[i]
            if (coefficient != 0) {
                for (j in generator.indices) {
                    message[i + j] = message[i + j] xor
                        gfMultiply(generator[j], coefficient)
                }
            }
        }
        return message.copyOfRange(data.size, message.size)
    }

    // ---- Matrix construction ------------------------------------------

    private fun setFunction(
        modules: Array<BooleanArray>, function: Array<BooleanArray>,
        x: Int, y: Int, dark: Boolean,
    ) {
        if (x in modules.indices && y in modules.indices) {
            modules[y][x] = dark
            function[y][x] = true
        }
    }

    private fun drawFunctionPatterns(
        modules: Array<BooleanArray>, function: Array<BooleanArray>,
        version: Int,
    ) {
        val size = modules.size
        // Timing patterns.
        for (i in 0 until size) {
            setFunction(modules, function, 6, i, i % 2 == 0)
            setFunction(modules, function, i, 6, i % 2 == 0)
        }
        // Finder patterns with separators.
        drawFinder(modules, function, 3, 3)
        drawFinder(modules, function, size - 4, 3)
        drawFinder(modules, function, 3, size - 4)
        // Alignment patterns, skipping the three finder corners.
        val centers = ALIGNMENT_CENTERS[version - 1]
        for ((i, cy) in centers.withIndex()) {
            for ((j, cx) in centers.withIndex()) {
                val corner = (i == 0 && j == 0) ||
                    (i == 0 && j == centers.lastIndex) ||
                    (i == centers.lastIndex && j == 0)
                if (!corner) drawAlignment(modules, function, cx, cy)
            }
        }
        // Reserve format information (drawn for real per mask later)
        // and draw version information where required.
        drawFormatBits(modules, function, 0)
        if (version >= 7) drawVersionBits(modules, function, version)
    }

    private fun drawFinder(
        modules: Array<BooleanArray>, function: Array<BooleanArray>,
        cx: Int, cy: Int,
    ) {
        for (dy in -4..4) for (dx in -4..4) {
            val dist = max(abs(dx), abs(dy))
            // Dark border (3) and 3x3 centre (<=1); light ring (2)
            // and separator (4).
            setFunction(modules, function, cx + dx, cy + dy,
                dist != 2 && dist != 4)
        }
    }

    private fun drawAlignment(
        modules: Array<BooleanArray>, function: Array<BooleanArray>,
        cx: Int, cy: Int,
    ) {
        for (dy in -2..2) for (dx in -2..2) {
            setFunction(modules, function, cx + dx, cy + dy,
                max(abs(dx), abs(dy)) != 1)
        }
    }

    private fun drawFormatBits(
        modules: Array<BooleanArray>, function: Array<BooleanArray>,
        mask: Int,
    ) {
        val size = modules.size
        // Error level M indicator bits are 00; 5 data bits total.
        val data = mask
        var remainder = data
        repeat(10) {
            remainder = (remainder shl 1) xor
                ((remainder ushr 9) * 0x537)
        }
        val bits = ((data shl 10) or remainder) xor 0x5412
        fun bit(i: Int) = ((bits ushr i) and 1) != 0
        // First copy, around the top-left finder.
        for (i in 0..5) setFunction(modules, function, 8, i, bit(i))
        setFunction(modules, function, 8, 7, bit(6))
        setFunction(modules, function, 8, 8, bit(7))
        setFunction(modules, function, 7, 8, bit(8))
        for (i in 9..14) setFunction(modules, function, 14 - i, 8, bit(i))
        // Second copy, split along the other two finders.
        for (i in 0..7)
            setFunction(modules, function, size - 1 - i, 8, bit(i))
        for (i in 8..14)
            setFunction(modules, function, 8, size - 15 + i, bit(i))
        // Dark module.
        setFunction(modules, function, 8, size - 8, true)
    }

    private fun drawVersionBits(
        modules: Array<BooleanArray>, function: Array<BooleanArray>,
        version: Int,
    ) {
        val size = modules.size
        var remainder = version
        repeat(12) {
            remainder = (remainder shl 1) xor
                ((remainder ushr 11) * 0x1F25)
        }
        val bits = (version shl 12) or remainder
        for (i in 0..17) {
            val dark = ((bits ushr i) and 1) != 0
            setFunction(modules, function, size - 11 + i % 3, i / 3, dark)
            setFunction(modules, function, i / 3, size - 11 + i % 3, dark)
        }
    }

    private fun placeData(
        modules: Array<BooleanArray>, function: Array<BooleanArray>,
        codewords: IntArray,
    ) {
        val size = modules.size
        val totalBits = codewords.size * 8
        var bitIndex = 0
        var right = size - 1
        while (right >= 1) {
            if (right == 6) right = 5 // skip the vertical timing column
            val upward = ((right + 1) and 2) == 0
            for (vertical in 0 until size) {
                val y = if (upward) size - 1 - vertical else vertical
                for (j in 0..1) {
                    val x = right - j
                    if (!function[y][x]) {
                        // Modules past the final codeword are the
                        // remainder bits: light before masking.
                        modules[y][x] = if (bitIndex < totalBits) {
                            ((codewords[bitIndex / 8] ushr
                                (7 - bitIndex % 8)) and 1) != 0
                        } else false
                        bitIndex++
                    }
                }
            }
            right -= 2
        }
    }

    private fun applyMask(
        modules: Array<BooleanArray>, function: Array<BooleanArray>,
        mask: Int,
    ) {
        for (y in modules.indices) for (x in modules.indices) {
            if (!function[y][x] && maskBit(mask, x, y)) {
                modules[y][x] = !modules[y][x]
            }
        }
    }

    private fun maskBit(mask: Int, x: Int, y: Int): Boolean = when (mask) {
        0 -> (x + y) % 2 == 0
        1 -> y % 2 == 0
        2 -> x % 3 == 0
        3 -> (x + y) % 3 == 0
        4 -> (y / 2 + x / 3) % 2 == 0
        5 -> (x * y) % 2 + (x * y) % 3 == 0
        6 -> ((x * y) % 2 + (x * y) % 3) % 2 == 0
        else -> ((x + y) % 2 + (x * y) % 3) % 2 == 0
    }

    // ---- Mask penalty evaluation (spec rules 1-4) ---------------------

    private fun penaltyScore(modules: Array<BooleanArray>): Int {
        val size = modules.size
        var penalty = 0

        // Rule 1: runs of 5+ same-colour modules in rows/columns.
        for (y in 0 until size) {
            penalty += runPenalty(BooleanArray(size) { modules[y][it] })
            penalty += runPenalty(BooleanArray(size) { modules[it][y] })
        }
        // Rule 2: 2x2 blocks of the same colour.
        for (y in 0 until size - 1) for (x in 0 until size - 1) {
            val colour = modules[y][x]
            if (colour == modules[y][x + 1] &&
                colour == modules[y + 1][x] &&
                colour == modules[y + 1][x + 1]
            ) penalty += 3
        }
        // Rule 3: finder-like 1011101 pattern with a 4-module light
        // run on either side, in rows/columns.
        for (y in 0 until size) {
            penalty += finderLikePenalty(BooleanArray(size) { modules[y][it] })
            penalty += finderLikePenalty(BooleanArray(size) { modules[it][y] })
        }
        // Rule 4: deviation of the dark-module proportion from 50%.
        val dark = modules.sumOf { row -> row.count { it } }
        val total = size * size
        val k = (abs(dark * 20 - total * 10) + total - 1) / total - 1
        penalty += max(0, k) * 10
        return penalty
    }

    private fun runPenalty(line: BooleanArray): Int {
        var penalty = 0
        var runColour = line[0]
        var runLength = 1
        for (i in 1 until line.size) {
            if (line[i] == runColour) {
                runLength++
            } else {
                if (runLength >= 5) penalty += 3 + (runLength - 5)
                runColour = line[i]
                runLength = 1
            }
        }
        if (runLength >= 5) penalty += 3 + (runLength - 5)
        return penalty
    }

    private fun finderLikePenalty(line: BooleanArray): Int {
        var penalty = 0
        for (i in 0..line.size - 11) {
            var window = 0
            for (j in 0..10) window = (window shl 1) or if (line[i + j]) 1 else 0
            if (window == 0b00001011101 || window == 0b10111010000) {
                penalty += 40
            }
        }
        return penalty
    }

    // ---- Specification tables (error level M) -------------------------
    // Per version 1..40: EC codewords per block, then for each block
    // group: number of blocks, data codewords per block.
    private val EC_BLOCKS_M: Array<IntArray> = arrayOf(
        intArrayOf(10, 1, 16),          // 1
        intArrayOf(16, 1, 28),          // 2
        intArrayOf(26, 1, 44),          // 3
        intArrayOf(18, 2, 32),          // 4
        intArrayOf(24, 2, 43),          // 5
        intArrayOf(16, 4, 27),          // 6
        intArrayOf(18, 4, 31),          // 7
        intArrayOf(22, 2, 38, 2, 39),   // 8
        intArrayOf(22, 3, 36, 2, 37),   // 9
        intArrayOf(26, 4, 43, 1, 44),   // 10
        intArrayOf(30, 1, 50, 4, 51),   // 11
        intArrayOf(22, 6, 36, 2, 37),   // 12
        intArrayOf(22, 8, 37, 1, 38),   // 13
        intArrayOf(24, 4, 40, 5, 41),   // 14
        intArrayOf(24, 5, 41, 5, 42),   // 15
        intArrayOf(28, 7, 45, 3, 46),   // 16
        intArrayOf(28, 10, 46, 1, 47),  // 17
        intArrayOf(26, 9, 43, 4, 44),   // 18
        intArrayOf(26, 3, 44, 11, 45),  // 19
        intArrayOf(26, 3, 41, 13, 42),  // 20
        intArrayOf(26, 17, 42),         // 21
        intArrayOf(28, 17, 46),         // 22
        intArrayOf(28, 4, 47, 14, 48),  // 23
        intArrayOf(28, 6, 45, 14, 46),  // 24
        intArrayOf(28, 8, 47, 13, 48),  // 25
        intArrayOf(28, 19, 46, 4, 47),  // 26
        intArrayOf(28, 22, 45, 3, 46),  // 27
        intArrayOf(28, 3, 45, 23, 46),  // 28
        intArrayOf(28, 21, 45, 7, 46),  // 29
        intArrayOf(28, 19, 47, 10, 48), // 30
        intArrayOf(28, 2, 46, 29, 47),  // 31
        intArrayOf(28, 10, 46, 23, 47), // 32
        intArrayOf(28, 14, 46, 21, 47), // 33
        intArrayOf(28, 14, 46, 23, 47), // 34
        intArrayOf(28, 12, 47, 26, 48), // 35
        intArrayOf(28, 6, 47, 34, 48),  // 36
        intArrayOf(28, 29, 46, 14, 47), // 37
        intArrayOf(28, 13, 46, 32, 47), // 38
        intArrayOf(28, 40, 47, 7, 48),  // 39
        intArrayOf(28, 18, 47, 31, 48), // 40
    )

    // Alignment pattern centre coordinates per version 1..40.
    private val ALIGNMENT_CENTERS: Array<IntArray> = arrayOf(
        intArrayOf(),                                  // 1
        intArrayOf(6, 18),                             // 2
        intArrayOf(6, 22),                             // 3
        intArrayOf(6, 26),                             // 4
        intArrayOf(6, 30),                             // 5
        intArrayOf(6, 34),                             // 6
        intArrayOf(6, 22, 38),                         // 7
        intArrayOf(6, 24, 42),                         // 8
        intArrayOf(6, 26, 46),                         // 9
        intArrayOf(6, 28, 50),                         // 10
        intArrayOf(6, 30, 54),                         // 11
        intArrayOf(6, 32, 58),                         // 12
        intArrayOf(6, 34, 62),                         // 13
        intArrayOf(6, 26, 46, 66),                     // 14
        intArrayOf(6, 26, 48, 70),                     // 15
        intArrayOf(6, 26, 50, 74),                     // 16
        intArrayOf(6, 30, 54, 78),                     // 17
        intArrayOf(6, 30, 56, 82),                     // 18
        intArrayOf(6, 30, 58, 86),                     // 19
        intArrayOf(6, 34, 62, 90),                     // 20
        intArrayOf(6, 28, 50, 72, 94),                 // 21
        intArrayOf(6, 26, 50, 74, 98),                 // 22
        intArrayOf(6, 30, 54, 78, 102),                // 23
        intArrayOf(6, 28, 54, 80, 106),                // 24
        intArrayOf(6, 32, 58, 84, 110),                // 25
        intArrayOf(6, 30, 58, 86, 114),                // 26
        intArrayOf(6, 34, 62, 90, 118),                // 27
        intArrayOf(6, 26, 50, 74, 98, 122),            // 28
        intArrayOf(6, 30, 54, 78, 102, 126),           // 29
        intArrayOf(6, 26, 52, 78, 104, 130),           // 30
        intArrayOf(6, 30, 56, 82, 108, 134),           // 31
        intArrayOf(6, 34, 60, 86, 112, 138),           // 32
        intArrayOf(6, 30, 58, 86, 114, 142),           // 33
        intArrayOf(6, 34, 62, 90, 118, 146),           // 34
        intArrayOf(6, 30, 54, 78, 102, 126, 150),      // 35
        intArrayOf(6, 24, 50, 76, 102, 128, 154),      // 36
        intArrayOf(6, 28, 54, 80, 106, 132, 158),      // 37
        intArrayOf(6, 32, 58, 84, 110, 136, 162),      // 38
        intArrayOf(6, 26, 54, 82, 110, 138, 166),      // 39
        intArrayOf(6, 30, 58, 86, 114, 142, 170),      // 40
    )
}
