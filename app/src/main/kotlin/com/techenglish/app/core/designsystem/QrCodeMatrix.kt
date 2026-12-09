package com.techenglish.app.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private data class QrVersionSpec(
    val version: Int,
    val totalCodewords: Int,
    val ecCodewords: Int,
    val alignmentCenter: Int?
) {
    val size: Int get() = 17 + version * 4
    val dataCodewords: Int get() = totalCodewords - ecCodewords
}

private val QR_VERSION_SPECS = listOf(
    QrVersionSpec(version = 1, totalCodewords = 26, ecCodewords = 7, alignmentCenter = null),
    QrVersionSpec(version = 2, totalCodewords = 44, ecCodewords = 10, alignmentCenter = 18),
    QrVersionSpec(version = 3, totalCodewords = 70, ecCodewords = 15, alignmentCenter = 22),
    QrVersionSpec(version = 4, totalCodewords = 100, ecCodewords = 20, alignmentCenter = 26),
    QrVersionSpec(version = 5, totalCodewords = 134, ecCodewords = 26, alignmentCenter = 30)
)

// Level L (01), Mask 0 (000) -> 15-bit BCH(15,5) format info XOR 0x5412
private const val QR_FORMAT_L_MASK0 = 0x77C4

private object QrGalois256 {
    val exp = IntArray(512)
    val log = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            exp[i] = x
            log[x] = i
            x = x shl 1
            if ((x and 0x100) != 0) x = x xor 0x11D
        }
        for (i in 255 until 512) exp[i] = exp[i - 255]
    }

    fun mul(a: Int, b: Int): Int = if (a == 0 || b == 0) 0 else exp[log[a] + log[b]]
}

private fun buildGeneratorPoly(degree: Int): IntArray {
    var poly = intArrayOf(1)
    for (i in 0 until degree) {
        val next = IntArray(poly.size + 1)
        val root = QrGalois256.exp[i]
        for (j in poly.indices) {
            next[j] = next[j] xor poly[j]
            next[j + 1] = next[j + 1] xor QrGalois256.mul(poly[j], root)
        }
        poly = next
    }
    return poly
}

private fun computeReedSolomonEc(data: IntArray, ecCount: Int): IntArray {
    val gen = buildGeneratorPoly(ecCount)
    val work = IntArray(data.size + ecCount)
    data.copyInto(work)
    for (i in data.indices) {
        val factor = work[i]
        if (factor != 0) {
            for (j in gen.indices) {
                work[i + j] = work[i + j] xor QrGalois256.mul(gen[j], factor)
            }
        }
    }
    return work.copyOfRange(data.size, work.size)
}

/**
 * Pure-Kotlin ISO/IEC 18004 QR Code encoder (Byte mode, Error Correction Level L, Versions 1..5).
 */
fun encodeQrMatrix(text: String): List<BooleanArray> {
    val rawBytes = text.toByteArray(Charsets.UTF_8)
    val maxBytes = QR_VERSION_SPECS.last().dataCodewords - 2
    val payload = if (rawBytes.size <= maxBytes) rawBytes else rawBytes.copyOf(maxBytes)
    val spec = QR_VERSION_SPECS.first { it.dataCodewords >= 2 + payload.size }

    val bitStream = ArrayList<Int>(spec.dataCodewords * 8)
    fun appendBits(value: Int, count: Int) {
        for (shift in (count - 1) downTo 0) {
            bitStream.add((value ushr shift) and 1)
        }
    }

    // Mode 0100 (Byte), 8-bit character count (Versions 1..9)
    appendBits(0b0100, 4)
    appendBits(payload.size, 8)
    payload.forEach { b -> appendBits(b.toInt() and 0xFF, 8) }

    val capacityBits = spec.dataCodewords * 8
    val terminatorLen = minOf(4, capacityBits - bitStream.size)
    appendBits(0, terminatorLen)
    while (bitStream.size % 8 != 0) bitStream.add(0)

    val padBytes = intArrayOf(0xEC, 0x11)
    var padIdx = 0
    while (bitStream.size < capacityBits) {
        appendBits(padBytes[padIdx % 2], 8)
        padIdx++
    }

    val dataCodewords = IntArray(spec.dataCodewords) { idx ->
        var v = 0
        for (bit in 0 until 8) {
            v = (v shl 1) or bitStream[idx * 8 + bit]
        }
        v
    }
    val ecCodewords = computeReedSolomonEc(dataCodewords, spec.ecCodewords)
    val fullCodewords = dataCodewords + ecCodewords

    val totalBits = ArrayList<Int>(fullCodewords.size * 8 + 7)
    fullCodewords.forEach { cw ->
        for (bit in 7 downTo 0) totalBits.add((cw ushr bit) and 1)
    }
    if (spec.version >= 2) repeat(7) { totalBits.add(0) }

    val n = spec.size
    val modules = Array(n) { BooleanArray(n) }
    val reserved = Array(n) { BooleanArray(n) }

    fun setFunction(r: Int, c: Int, dark: Boolean) {
        if (r in 0 until n && c in 0 until n) {
            modules[r][c] = dark
            reserved[r][c] = true
        }
    }

    fun placeFinder(top: Int, left: Int) {
        for (dr in -1..7) {
            for (dc in -1..7) {
                val dark = dr in 0..6 && dc in 0..6 &&
                    (dr == 0 || dr == 6 || dc == 0 || dc == 6 || (dr in 2..4 && dc in 2..4))
                setFunction(top + dr, left + dc, dark)
            }
        }
    }

    placeFinder(0, 0)
    placeFinder(0, n - 7)
    placeFinder(n - 7, 0)

    spec.alignmentCenter?.let { center ->
        for (dr in -2..2) {
            for (dc in -2..2) {
                val dark = dr == -2 || dr == 2 || dc == -2 || dc == 2 || (dr == 0 && dc == 0)
                setFunction(center + dr, center + dc, dark)
            }
        }
    }

    for (i in 8 until (n - 8)) {
        val dark = i % 2 == 0
        if (!reserved[6][i]) setFunction(6, i, dark)
        if (!reserved[i][6]) setFunction(i, 6, dark)
    }

    // Reserve format info cells & dark module before placing data bits
    for (i in 0..8) {
        if (i != 6) {
            reserved[8][i] = true
            reserved[i][8] = true
        }
    }
    for (i in 1..7) reserved[n - i][8] = true
    for (i in 1..8) reserved[8][n - i] = true
    setFunction(4 * spec.version + 9, 8, true)

    var bitIdx = 0
    var upward = true
    var col = n - 1
    while (col >= 1) {
        if (col == 6) col--
        for (step in 0 until n) {
            val row = if (upward) (n - 1 - step) else step
            for (offset in 0..1) {
                val c = col - offset
                if (!reserved[row][c]) {
                    val dataBit = if (bitIdx < totalBits.size) totalBits[bitIdx++] == 1 else false
                    val maskBit = (row + c) % 2 == 0
                    modules[row][c] = dataBit xor maskBit
                }
            }
        }
        col -= 2
        upward = !upward
    }

    // Write format info (Level L, Mask 0)
    for (i in 0..14) {
        val dark = ((QR_FORMAT_L_MASK0 ushr i) and 1) == 1
        // Copy 1: around top-left finder
        when {
            i < 6 -> modules[i][8] = dark
            i < 8 -> modules[i + 1][8] = dark
            else -> modules[8][14 - i] = dark
        }
        // Copy 2: top-right & bottom-left
        when {
            i < 8 -> modules[8][n - 1 - i] = dark
            else -> modules[n - 15 + i][8] = dark
        }
    }

    return modules.toList()
}

/**
 * Renders a crisp scannable ISO/IEC 18004 QR code on a high-contrast white quiet zone.
 */
@Composable
fun TactileQrCode(
    content: String,
    modifier: Modifier = Modifier,
    size: Dp = 112.dp
) {
    val palette = TactileTheme.palette
    val matrix = remember(content) { encodeQrMatrix(content) }
    val shape = RoundedCornerShape(12.dp)

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(Color.White)
            .border(TactileContract.BorderWidth, palette.borderSubtle, shape)
            .padding(8.dp)
            .semantics { contentDescription = "QR-код приглашения" }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val dim = matrix.size.coerceAtLeast(1)
            val moduleSize = this.size.minDimension / dim
            for (r in 0 until dim) {
                val row = matrix[r]
                for (c in 0 until dim) {
                    if (row[c]) {
                        drawRect(
                            color = Color.Black,
                            topLeft = Offset(c * moduleSize, r * moduleSize),
                            size = Size(moduleSize + 0.35f, moduleSize + 0.35f)
                        )
                    }
                }
            }
        }
    }
}
