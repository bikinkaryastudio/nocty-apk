package com.example.system

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Pure Kotlin QR Code Matrix encoder (Version 3-L, 29x29 modules, Byte mode, up to 53 bytes)
 * with authentic GF(256) Reed-Solomon ECC so `nocty://twin/{roomCode}` scans cleanly.
 */
object QrCodeGenerator {
    private const val SIZE = 29
    private const val TOTAL_CODEWORDS = 70
    private const val DATA_CODEWORDS = 55
    private const val ECC_CODEWORDS = 15

    private val EXP = IntArray(512)
    private val LOG = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            EXP[i] = x
            LOG[x] = i
            x = x shl 1
            if (x and 0x100 != 0) x = x xor 0x11D
        }
        for (i in 255 until 512) {
            EXP[i] = EXP[i - 255]
        }
    }

    private fun gfMul(a: Int, b: Int): Int {
        if (a == 0 || b == 0) return 0
        return EXP[LOG[a] + LOG[b]]
    }

    private fun rsGeneratorPoly(degree: Int): IntArray {
        var poly = intArrayOf(1)
        for (i in 0 until degree) {
            val next = IntArray(poly.size + 1)
            val root = EXP[i]
            for (j in poly.indices) {
                next[j] = next[j] xor poly[j]
                next[j + 1] = next[j + 1] xor gfMul(poly[j], root)
            }
            poly = next
        }
        return poly
    }

    private fun computeRsEcc(data: ByteArray, eccLen: Int): ByteArray {
        val gen = rsGeneratorPoly(eccLen)
        val res = IntArray(eccLen)
        for (b in data) {
            val factor = (b.toInt() and 0xFF) xor res[0]
            System.arraycopy(res, 1, res, 0, eccLen - 1)
            res[eccLen - 1] = 0
            for (j in 0 until eccLen) {
                res[j] = res[j] xor gfMul(gen[j + 1], factor)
            }
        }
        return ByteArray(eccLen) { res[it].toByte() }
    }

    fun encode(text: String): Array<BooleanArray> {
        val bytes = text.toByteArray(Charsets.UTF_8).take(52).toByteArray()
        val bits = ArrayList<Int>(DATA_CODEWORDS * 8)

        fun appendBits(value: Int, len: Int) {
            for (i in len - 1 downTo 0) {
                bits.add((value ushr i) and 1)
            }
        }

        // Mode indicator: Byte = 0100 (4 bits), char count = 8 bits for V3
        appendBits(0b0100, 4)
        appendBits(bytes.size, 8)
        for (b in bytes) appendBits(b.toInt() and 0xFF, 8)
        // Terminator
        val maxDataBits = DATA_CODEWORDS * 8
        val rem = (maxDataBits - bits.size).coerceAtMost(4)
        appendBits(0, rem)
        while (bits.size % 8 != 0) bits.add(0)
        var padByte = 0xEC
        while (bits.size < maxDataBits) {
            appendBits(padByte, 8)
            padByte = if (padByte == 0xEC) 0x11 else 0xEC
        }

        val dataCodewords = ByteArray(DATA_CODEWORDS) { i ->
            var v = 0
            for (b in 0 until 8) v = (v shl 1) or bits[i * 8 + b]
            v.toByte()
        }
        val ecc = computeRsEcc(dataCodewords, ECC_CODEWORDS)
        val allCodewords = ByteArray(TOTAL_CODEWORDS)
        System.arraycopy(dataCodewords, 0, allCodewords, 0, DATA_CODEWORDS)
        System.arraycopy(ecc, 0, allCodewords, DATA_CODEWORDS, ECC_CODEWORDS)

        val matrix = Array(SIZE) { BooleanArray(SIZE) }
        val isFunction = Array(SIZE) { BooleanArray(SIZE) }

        fun setFn(r: Int, c: Int, v: Boolean) {
            if (r in 0 until SIZE && c in 0 until SIZE) {
                matrix[r][c] = v
                isFunction[r][c] = true
            }
        }

        fun drawFinder(top: Int, left: Int) {
            for (dr in -1..7) {
                for (dc in -1..7) {
                    val rr = top + dr
                    val cc = left + dc
                    if (rr !in 0 until SIZE || cc !in 0 until SIZE) continue
                    val on = dr in 0..6 && dc in 0..6 && (
                        dr == 0 || dr == 6 || dc == 0 || dc == 6 || (dr in 2..4 && dc in 2..4)
                        )
                    setFn(rr, cc, on)
                }
            }
        }

        drawFinder(0, 0)
        drawFinder(0, SIZE - 7)
        drawFinder(SIZE - 7, 0)

        // Alignment pattern at (22, 22) for Version 3
        for (dr in -2..2) {
            for (dc in -2..2) {
                val on = maxOf(kotlin.math.abs(dr), kotlin.math.abs(dc)) != 1
                setFn(22 + dr, 22 + dc, on)
            }
        }

        // Timing patterns
        for (i in 8 until SIZE - 8) {
            val v = (i % 2 == 0)
            setFn(6, i, v)
            setFn(i, 6, v)
        }
        // Dark module
        setFn(SIZE - 8, 8, true)

        // Format info reserve + write (Mask 0, ECC Level L -> 01 + 000 = 0x77C4 -> 111011111000100)
        val formatBits = 0b111011111000100
        for (i in 0..5) {
            val bit = ((formatBits ushr (14 - i)) and 1) == 1
            setFn(8, i, bit)
            setFn(SIZE - 1 - i, 8, bit)
        }
        setFn(8, 7, ((formatBits ushr 8) and 1) == 1)
        setFn(8, 8, ((formatBits ushr 7) and 1) == 1)
        setFn(7, 8, ((formatBits ushr 6) and 1) == 1)
        for (i in 9..14) {
            val bit = ((formatBits ushr (14 - i)) and 1) == 1
            setFn(14 - i, 8, bit)
        }
        for (i in 0..7) {
            val bit = ((formatBits ushr (7 - i)) and 1) == 1
            setFn(8, SIZE - 8 + i, bit)
        }
        setFn(SIZE - 7, 8, ((formatBits ushr 7) and 1) == 1)

        // Place data bits in zigzag
        var bitIdx = 0
        val totalBits = allCodewords.size * 8
        var up = true
        var col = SIZE - 1
        while (col >= 1) {
            if (col == 6) col--
            for (step in 0 until SIZE) {
                val r = if (up) (SIZE - 1 - step) else step
                for (dc in 0..1) {
                    val c = col - dc
                    if (!isFunction[r][c]) {
                        val rawBit = if (bitIdx < totalBits) {
                            val b = allCodewords[bitIdx ushr 3].toInt() and 0xFF
                            ((b ushr (7 - (bitIdx and 7))) and 1) == 1
                        } else false
                        bitIdx++
                        // Mask 0: (r + c) % 2 == 0
                        matrix[r][c] = rawBit xor ((r + c) % 2 == 0)
                    }
                }
            }
            up = !up
            col -= 2
        }
        return matrix
    }
}

@Composable
fun NoctyQrCodeCard(
    payload: String,
    modifier: Modifier = Modifier
) {
    val matrix = remember(payload) { QrCodeGenerator.encode(payload) }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White)
            .padding(14.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val count = matrix.size
            val cellW = size.width / count
            val cellH = size.height / count
            for (r in 0 until count) {
                for (c in 0 until count) {
                    if (matrix[r][c]) {
                        drawRect(
                            color = Color(0xFF0E1016),
                            topLeft = Offset(c * cellW, r * cellH),
                            size = Size(cellW + 0.5f, cellH + 0.5f)
                        )
                    }
                }
            }
        }
    }
}
