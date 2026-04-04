package com.photobooth.app.utils

import android.graphics.Bitmap
import java.io.BufferedOutputStream
import java.io.FileOutputStream
import java.io.OutputStream

/**
 * Animated GIF encoder — fixed implementation.
 * Based on standard GIF89a spec.
 */
class AnimatedGifEncoder {
    private var delay = 10       // centiseconds (100ms default)
    private var repeat = 0       // 0 = loop forever
    private var frameCount = 0
    private var out: OutputStream? = null
    private var width = 0
    private var height = 0

    fun setDelay(ms: Int) { delay = ms / 10 }
    fun setRepeat(count: Int) { repeat = count }

    fun start(filePath: String): Boolean {
        return try {
            out = BufferedOutputStream(FileOutputStream(filePath))
            true
        } catch (e: Exception) { false }
    }

    fun addFrame(bitmap: Bitmap): Boolean {
        val stream = out ?: return false
        val w = bitmap.width
        val h = bitmap.height

        if (frameCount == 0) {
            width = w; height = h
            // GIF header
            stream.write("GIF89a".toByteArray())
            // Logical Screen Descriptor
            writeShort(stream, w)
            writeShort(stream, h)
            stream.write(0xF7)  // global color table flag=1, color resolution=8, sort=0, size=256
            stream.write(0)     // background color index
            stream.write(0)     // pixel aspect ratio
            // Global color table (256 * 3 = 768 bytes) — dummy, akan di-override per frame
            repeat(768) { stream.write(0) }
            // Netscape loop extension
            stream.write(0x21); stream.write(0xFF); stream.write(11)
            stream.write("NETSCAPE2.0".toByteArray())
            stream.write(3); stream.write(1)
            writeShort(stream, repeat)
            stream.write(0)
        }

        // Quantize bitmap ke 256 warna
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        val (palette, indexed) = quantize256(pixels)

        // Graphic Control Extension
        stream.write(0x21); stream.write(0xF9); stream.write(4)
        stream.write(0x00)          // disposal = do not dispose, no user input
        writeShort(stream, delay)   // delay in centiseconds
        stream.write(0)             // transparent color index (none)
        stream.write(0)             // block terminator

        // Image Descriptor
        stream.write(0x2C)
        writeShort(stream, 0); writeShort(stream, 0)  // left, top
        writeShort(stream, w); writeShort(stream, h)  // width, height
        stream.write(0x87)  // local color table flag=1, interlace=0, size=256 (2^(7+1)=256)

        // Local color table (256 * 3 bytes)
        stream.write(palette)

        // Image data via LZW
        stream.write(8)  // LZW minimum code size = 8 for 256 colors
        lzwEncode(stream, indexed, 8)
        stream.write(0)  // block terminator

        frameCount++
        return true
    }

    fun finish(): Boolean {
        val stream = out ?: return false
        stream.write(0x3B)  // GIF trailer
        stream.flush()
        stream.close()
        out = null
        frameCount = 0
        return true
    }

    private fun writeShort(out: OutputStream, v: Int) {
        out.write(v and 0xFF)
        out.write((v shr 8) and 0xFF)
    }

    /**
     * Quantize pixels ke 256 warna menggunakan median cut sederhana.
     * Return: Pair(palette ByteArray 768 bytes, indexed ByteArray)
     */
    private fun quantize256(pixels: IntArray): Pair<ByteArray, ByteArray> {
        // Hitung frekuensi warna (5-bit per channel = 32768 kemungkinan)
        val freq = HashMap<Int, Int>(4096)
        pixels.forEach { px ->
            val r = (px shr 16) and 0xFF
            val g = (px shr 8) and 0xFF
            val b = px and 0xFF
            // Quantize ke 5-bit per channel
            val key = ((r shr 3) shl 10) or ((g shr 3) shl 5) or (b shr 3)
            freq[key] = (freq[key] ?: 0) + 1
        }

        // Ambil 256 warna paling sering
        val topColors = freq.entries.sortedByDescending { it.value }.take(256)
        val palette = ByteArray(768)
        val colorList = Array(256) { Triple(0, 0, 0) }

        topColors.forEachIndexed { i, entry ->
            val key = entry.key
            val r = ((key shr 10) and 0x1F) shl 3
            val g = ((key shr 5) and 0x1F) shl 3
            val b = (key and 0x1F) shl 3
            colorList[i] = Triple(r, g, b)
            palette[i * 3] = r.toByte()
            palette[i * 3 + 1] = g.toByte()
            palette[i * 3 + 2] = b.toByte()
        }

        // Map setiap pixel ke index palette terdekat
        val indexed = ByteArray(pixels.size)
        pixels.forEachIndexed { i, px ->
            val r = (px shr 16) and 0xFF
            val g = (px shr 8) and 0xFF
            val b = px and 0xFF
            var best = 0
            var bestDist = Int.MAX_VALUE
            colorList.forEachIndexed { j, (pr, pg, pb) ->
                val d = (r - pr) * (r - pr) + (g - pg) * (g - pg) + (b - pb) * (b - pb)
                if (d < bestDist) { bestDist = d; best = j }
            }
            indexed[i] = best.toByte()
        }
        return palette to indexed
    }

    /**
     * LZW encoding untuk GIF.
     * minCodeSize = 8 untuk 256 warna.
     */
    private fun lzwEncode(out: OutputStream, pixels: ByteArray, minCodeSize: Int) {
        val clearCode = 1 shl minCodeSize
        val eofCode = clearCode + 1
        var codeSize = minCodeSize + 1
        var maxCode = 1 shl codeSize
        val table = HashMap<Long, Int>(8192)
        var nextCode = eofCode + 1
        var accum = 0
        var accumBits = 0
        val buf = ByteArray(256)
        var bufLen = 0

        fun flushBuf() {
            if (bufLen > 0) { out.write(bufLen); out.write(buf, 0, bufLen); bufLen = 0 }
        }

        fun writeCode(code: Int) {
            var c = code
            var bits = codeSize
            accum = accum or (c shl accumBits)
            accumBits += bits
            while (accumBits >= 8) {
                buf[bufLen++] = (accum and 0xFF).toByte()
                accum = accum ushr 8; accumBits -= 8
                if (bufLen >= 254) flushBuf()
            }
        }

        writeCode(clearCode)
        if (pixels.isEmpty()) { writeCode(eofCode); if (accumBits > 0) writeCode(0); flushBuf(); return }

        var prefix = pixels[0].toInt() and 0xFF
        for (i in 1 until pixels.size) {
            val c = pixels[i].toInt() and 0xFF
            val key = (prefix.toLong() shl 12) or c.toLong()
            val code = table[key]
            if (code != null) {
                prefix = code
            } else {
                writeCode(prefix)
                if (nextCode < 4096) {
                    table[key] = nextCode++
                    if (nextCode > maxCode && codeSize < 12) { codeSize++; maxCode = 1 shl codeSize }
                } else {
                    writeCode(clearCode)
                    table.clear(); nextCode = eofCode + 1; codeSize = minCodeSize + 1; maxCode = 1 shl codeSize
                }
                prefix = c
            }
        }
        writeCode(prefix)
        writeCode(eofCode)
        if (accumBits > 0) { accum = accum or (0 shl accumBits); buf[bufLen++] = (accum and 0xFF).toByte() }
        flushBuf()
    }
}
