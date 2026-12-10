package com.example.util

import java.nio.charset.StandardCharsets

/**
 * Pure-Kotlin ISO/IEC 18004 QR Code matrix generator (Byte mode, ECC Level M, Versions 1..6)
 * so UPI QR codes (e.g. upi://pay?pa=rajuearinghelp@fam...) render natively on Compose Canvas.
 */
object QrCodeGenerator {

    data class QrMatrix(val size: Int, val modules: BooleanArray) {
        operator fun get(x: Int, y: Int): Boolean = modules[y * size + x]
    }

    // Version 1..6 capacities in bytes for ECC Level M:
    // V1(21): 14, V2(25): 26, V3(29): 42, V4(33): 62, V5(37): 84, V6(41): 106
    private data class VersionSpec(
        val version: Int,
        val totalCodewords: Int,
        val eccPerBlock: Int,
        val numBlocks: Int,
        val alignPos: IntArray
    )

    private val SPECS = listOf(
        VersionSpec(1, 26, 10, 1, intArrayOf()),
        VersionSpec(2, 44, 16, 1, intArrayOf(6, 18)),
        VersionSpec(3, 70, 26, 1, intArrayOf(6, 22)),
        VersionSpec(4, 100, 18, 2, intArrayOf(6, 26)),
        VersionSpec(5, 134, 24, 2, intArrayOf(6, 30)),
        VersionSpec(6, 172, 16, 4, intArrayOf(6, 34))
    )

    fun encode(text: String): QrMatrix {
        val dataBytes = text.toByteArray(StandardCharsets.UTF_8)
        val spec = SPECS.firstOrNull { spec ->
            val dataCapacityBytes = spec.totalCodewords - spec.eccPerBlock * spec.numBlocks
            // 4 bits mode + 8 bits length + payload + 4 bits terminator
            (4 + 8 + dataBytes.size * 8 + 4 + 7) / 8 <= dataCapacityBytes
        } ?: SPECS.last()

        val dataCodewordsCount = spec.totalCodewords - spec.eccPerBlock * spec.numBlocks
        val bits = MutableBitBuffer()
        bits.appendBits(0b0100, 4) // Byte mode
        val maxBytes = dataCodewordsCount - 2
        val payload = if (dataBytes.size > maxBytes) dataBytes.copyOf(maxBytes) else dataBytes
        bits.appendBits(payload.size, 8)
        for (b in payload) {
            bits.appendBits(b.toInt() and 0xFF, 8)
        }
        val targetBits = dataCodewordsCount * 8
        val terminator = minOf(4, targetBits - bits.length)
        bits.appendBits(0, terminator)
        while (bits.length % 8 != 0) bits.appendBits(0, 1)
        var padIndex = 0
        while (bits.length < targetBits) {
            bits.appendBits(if (padIndex % 2 == 0) 0xEC else 0x11, 8)
            padIndex++
        }

        val dataCodewords = bits.toByteArray()
        val finalCodewords = interleaveWithEcc(dataCodewords, spec)

        val size = spec.version * 4 + 17
        val modules = BooleanArray(size * size)
        val isFunction = BooleanArray(size * size)

        drawFunctionPatterns(size, spec.alignPos, modules, isFunction)
        drawCodewords(size, finalCodewords, modules, isFunction)

        // Pick mask 0..7 with lowest penalty
        var bestMask = 0
        var bestPenalty = Int.MAX_VALUE
        for (mask in 0..7) {
            val candidate = modules.clone()
            applyMask(size, mask, candidate, isFunction)
            drawFormatBits(size, mask, candidate)
            val penalty = computePenalty(size, candidate)
            if (penalty < bestPenalty) {
                bestPenalty = penalty
                bestMask = mask
            }
        }
        applyMask(size, bestMask, modules, isFunction)
        drawFormatBits(size, bestMask, modules)
        return QrMatrix(size, modules)
    }

    private class MutableBitBuffer {
        private val bytes = ArrayList<Int>()
        var length = 0
            private set

        fun appendBits(value: Int, bitCount: Int) {
            for (i in bitCount - 1 downTo 0) {
                val bit = (value ushr i) and 1
                if (length % 8 == 0) bytes.add(0)
                if (bit == 1) {
                    val idx = length / 8
                    bytes[idx] = bytes[idx] or (1 shl (7 - (length % 8)))
                }
                length++
            }
        }

        fun toByteArray(): IntArray = bytes.toIntArray()
    }

    private fun interleaveWithEcc(data: IntArray, spec: VersionSpec): IntArray {
        val numBlocks = spec.numBlocks
        val eccLen = spec.eccPerBlock
        val shortBlockDataLen = data.size / numBlocks
        val numLongBlocks = data.size % numBlocks
        val blocks = ArrayList<IntArray>(numBlocks)
        val eccBlocks = ArrayList<IntArray>(numBlocks)
        val divisor = rsComputeDivisor(eccLen)

        var offset = 0
        for (i in 0 until numBlocks) {
            val len = shortBlockDataLen + if (i >= numBlocks - numLongBlocks) 1 else 0
            val block = data.copyOfRange(offset, offset + len)
            offset += len
            blocks.add(block)
            eccBlocks.add(rsComputeRemainder(block, divisor))
        }

        val result = IntArray(spec.totalCodewords)
        var k = 0
        val maxDataLen = shortBlockDataLen + if (numLongBlocks > 0) 1 else 0
        for (i in 0 until maxDataLen) {
            for (b in 0 until numBlocks) {
                if (i < blocks[b].size) result[k++] = blocks[b][i]
            }
        }
        for (i in 0 until eccLen) {
            for (b in 0 until numBlocks) {
                result[k++] = eccBlocks[b][i]
            }
        }
        return result
    }

    private fun rsComputeDivisor(degree: Int): IntArray {
        val result = IntArray(degree)
        result[degree - 1] = 1
        var root = 1
        for (i in 0 until degree) {
            for (j in 0 until degree) {
                result[j] = rsMultiply(result[j], root)
                if (j + 1 < degree) result[j] = result[j] xor result[j + 1]
            }
            root = rsMultiply(root, 0x02)
        }
        return result
    }

    private fun rsComputeRemainder(data: IntArray, divisor: IntArray): IntArray {
        val result = IntArray(divisor.size)
        for (b in data) {
            val factor = b xor result[0]
            System.arraycopy(result, 1, result, 0, result.size - 1)
            result[result.size - 1] = 0
            for (i in divisor.indices) {
                result[i] = result[i] xor rsMultiply(divisor[i], factor)
            }
        }
        return result
    }

    private fun rsMultiply(x: Int, y: Int): Int {
        var z = 0
        for (i in 7 downTo 0) {
            z = (z shl 1) xor ((z ushr 7) * 0x11D)
            z = z xor (((y ushr i) and 1) * x)
        }
        return z
    }

    private fun drawFunctionPatterns(
        size: Int,
        alignPos: IntArray,
        modules: BooleanArray,
        isFunction: BooleanArray
    ) {
        // Timing patterns
        for (i in 0 until size) {
            setFunc(size, 6, i, i % 2 == 0, modules, isFunction)
            setFunc(size, i, 6, i % 2 == 0, modules, isFunction)
        }
        // 3 Finder patterns
        drawFinderPattern(size, 3, 3, modules, isFunction)
        drawFinderPattern(size, size - 4, 3, modules, isFunction)
        drawFinderPattern(size, 3, size - 4, modules, isFunction)
        // Alignment patterns
        for (i in alignPos.indices) {
            for (j in alignPos.indices) {
                if ((i == 0 && j == 0) || (i == 0 && j == alignPos.lastIndex) || (i == alignPos.lastIndex && j == 0)) {
                    continue
                }
                drawAlignmentPattern(size, alignPos[i], alignPos[j], modules, isFunction)
            }
        }
        // Format info placeholders
        for (i in 0..8) {
            if (i != 6) {
                setFunc(size, 8, i, false, modules, isFunction)
                setFunc(size, i, 8, false, modules, isFunction)
            }
        }
        for (i in size - 8 until size) {
            setFunc(size, 8, i, false, modules, isFunction)
            setFunc(size, i, 8, false, modules, isFunction)
        }
        setFunc(size, 8, size - 8, true, modules, isFunction) // Dark module
    }

    private fun drawFinderPattern(
        size: Int,
        x: Int,
        y: Int,
        modules: BooleanArray,
        isFunction: BooleanArray
    ) {
        for (dy in -4..4) {
            for (dx in -4..4) {
                val xx = x + dx
                val yy = y + dy
                if (xx in 0 until size && yy in 0 until size) {
                    val dist = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
                    setFunc(size, xx, yy, dist != 2 && dist != 4, modules, isFunction)
                }
            }
        }
    }

    private fun drawAlignmentPattern(
        size: Int,
        x: Int,
        y: Int,
        modules: BooleanArray,
        isFunction: BooleanArray
    ) {
        for (dy in -2..2) {
            for (dx in -2..2) {
                val dist = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
                setFunc(size, x + dx, y + dy, dist != 1, modules, isFunction)
            }
        }
    }

    private fun setFunc(
        size: Int,
        x: Int,
        y: Int,
        dark: Boolean,
        modules: BooleanArray,
        isFunction: BooleanArray
    ) {
        val idx = y * size + x
        modules[idx] = dark
        isFunction[idx] = true
    }

    private fun drawCodewords(
        size: Int,
        codewords: IntArray,
        modules: BooleanArray,
        isFunction: BooleanArray
    ) {
        var bitIdx = 0
        var right = size - 1
        while (right >= 1) {
            if (right == 6) right = 5
            for (vert in 0 until size) {
                for (j in 0..1) {
                    val x = right - j
                    val upward = ((right + 1) and 2) == 0
                    val y = if (upward) size - 1 - vert else vert
                    val idx = y * size + x
                    if (!isFunction[idx] && bitIdx < codewords.size * 8) {
                        modules[idx] = ((codewords[bitIdx ushr 3] ushr (7 - (bitIdx and 7))) and 1) != 0
                        bitIdx++
                    }
                }
            }
            right -= 2
        }
    }

    private fun applyMask(
        size: Int,
        mask: Int,
        modules: BooleanArray,
        isFunction: BooleanArray
    ) {
        for (y in 0 until size) {
            for (x in 0 until size) {
                val idx = y * size + x
                if (isFunction[idx]) continue
                val invert = when (mask) {
                    0 -> (x + y) % 2 == 0
                    1 -> y % 2 == 0
                    2 -> x % 3 == 0
                    3 -> (x + y) % 3 == 0
                    4 -> (x / 3 + y / 2) % 2 == 0
                    5 -> (x * y) % 2 + (x * y) % 3 == 0
                    6 -> ((x * y) % 2 + (x * y) % 3) % 2 == 0
                    else -> ((x + y) % 2 + (x * y) % 3) % 2 == 0
                }
                if (invert) modules[idx] = !modules[idx]
            }
        }
    }

    private fun drawFormatBits(size: Int, mask: Int, modules: BooleanArray) {
        // ECC Level M = 00
        val data = (0b00 shl 3) or mask
        var rem = data
        for (i in 0 until 10) {
            rem = (rem shl 1) xor ((rem ushr 9) * 0x537)
        }
        val bits = ((data shl 10) or rem) xor 0x5412
        for (i in 0..5) modules[i * size + 8] = ((bits ushr i) and 1) != 0
        modules[7 * size + 8] = ((bits ushr 6) and 1) != 0
        modules[8 * size + 8] = ((bits ushr 7) and 1) != 0
        modules[8 * size + 7] = ((bits ushr 8) and 1) != 0
        for (i in 9..14) modules[8 * size + (14 - i)] = ((bits ushr i) and 1) != 0
        for (i in 0..7) modules[8 * size + (size - 1 - i)] = ((bits ushr i) and 1) != 0
        for (i in 8..14) modules[(size - 15 + i) * size + 8] = ((bits ushr i) and 1) != 0
        modules[(size - 8) * size + 8] = true
    }

    private fun computePenalty(size: Int, modules: BooleanArray): Int {
        var penalty = 0
        // Adjacent modules in row/col
        for (y in 0 until size) {
            var runColor = false
            var runLen = 0
            for (x in 0 until size) {
                val c = modules[y * size + x]
                if (c == runColor) {
                    runLen++
                    if (runLen == 5) penalty += 3 else if (runLen > 5) penalty++
                } else {
                    runColor = c
                    runLen = 1
                }
            }
        }
        for (x in 0 until size) {
            var runColor = false
            var runLen = 0
            for (y in 0 until size) {
                val c = modules[y * size + x]
                if (c == runColor) {
                    runLen++
                    if (runLen == 5) penalty += 3 else if (runLen > 5) penalty++
                } else {
                    runColor = c
                    runLen = 1
                }
            }
        }
        // 2x2 blocks
        for (y in 0 until size - 1) {
            for (x in 0 until size - 1) {
                val c = modules[y * size + x]
                if (c == modules[y * size + x + 1] &&
                    c == modules[(y + 1) * size + x] &&
                    c == modules[(y + 1) * size + x + 1]
                ) {
                    penalty += 3
                }
            }
        }
        return penalty
    }
}
