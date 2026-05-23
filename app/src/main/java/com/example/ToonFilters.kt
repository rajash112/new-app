package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import kotlin.math.max
import kotlin.math.min

object ToonFilters {

    enum class FilterType(val displayName: String, val description: String) {
        NORMAL("Original", "Unfiltered photo"),
        CLASSIC_TOON("Classic Toon", "Cell-shaded posterized colors"),
        ANIME_GLOW("Anime Dream", "Saturated dreamy glowing palette"),
        漫画_INK("Manga Ink", "Deep ink pen comic lines"),
        POP_ART("Pop Art", "High-contrast bold retro cartoon"),
        CYBERPUNK("Cyber Toon", "Neon turquoise and hot pink split"),
        SKETCH("Pencil Sketch", "Hand-drawn charcoal borders")
    }

    // Downsizes bitmap if it's too large to prevent OutOfMemory and keep filters instant
    fun downscaleIfNeeded(src: Bitmap, maxDimension: Int = 800): Bitmap {
        val width = src.width
        val height = src.height
        if (width <= maxDimension && height <= maxDimension) {
            return src
        }
        val ratio = width.toFloat() / height.toFloat()
        val (newW, newH) = if (width > height) {
            Pair(maxDimension, (maxDimension / ratio).toInt())
        } else {
            Pair((maxDimension * ratio).toInt(), maxDimension)
        }
        return Bitmap.createScaledBitmap(src, newW, newH, true)
    }

    fun applyFilter(src: Bitmap, type: FilterType): Bitmap {
        val base = downscaleIfNeeded(src)
        return when (type) {
            FilterType.NORMAL -> base
            FilterType.CLASSIC_TOON -> applyClassicToon(base)
            FilterType.ANIME_GLOW -> applyAnimeGlow(base)
            FilterType.漫画_INK -> applyMangaInk(base)
            FilterType.POP_ART -> applyPopArt(base)
            FilterType.CYBERPUNK -> applyCyberpunk(base)
            FilterType.SKETCH -> applySketch(base)
        }
    }

    private fun applyClassicToon(src: Bitmap): Bitmap {
        val width = src.width
        val height = src.height
        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(width * height)
        src.getPixels(pixels, 0, width, 0, 0, width, height)

        for (i in pixels.indices) {
            val color = pixels[i]
            val a = (color shr 24) and 0xFF
            val r = (color shr 16) and 0xFF
            val g = (color shr 8) and 0xFF
            val b = color and 0xFF

            // Quantize / posterization into cartoon-like bands
            val nr = (r / 64) * 64 + 32
            val ng = (g / 64) * 64 + 32
            val nb = (b / 64) * 64 + 32

            pixels[i] = (a shl 24) or 
                    (min(255, nr) shl 16) or 
                    (min(255, ng) shl 8) or 
                    min(255, nb)
        }
        output.setPixels(pixels, 0, width, 0, 0, width, height)
        return output
    }

    private fun applyAnimeGlow(src: Bitmap): Bitmap {
        val width = src.width
        val height = src.height
        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(width * height)
        src.getPixels(pixels, 0, width, 0, 0, width, height)

        // Boost saturation and warm tones for anime dreamscape
        for (i in pixels.indices) {
            val color = pixels[i]
            val a = (color shr 24) and 0xFF
            var r = (color shr 16) and 0xFF
            var g = (color shr 8) and 0xFF
            var b = color and 0xFF

            // Increase saturation: push colors further from gray
            val gray = (0.299f * r + 0.587f * g + 0.114f * b).toInt()
            r = min(255, max(0, gray + ((r - gray) * 1.5f).toInt()))
            g = min(255, max(0, gray + ((g - gray) * 1.3f).toInt()))
            b = min(255, max(0, gray + ((b - gray) * 1.1f).toInt()))

            // Add warm sunset glow (shift towards yellow-orange)
            r = min(255, r + 20)
            g = min(255, g + 8)
            b = max(0, b - 15)

            pixels[i] = (a shl 24) or (r shl 16) or (g shl 8) or b
        }
        output.setPixels(pixels, 0, width, 0, 0, width, height)
        return output
    }

    private fun applyMangaInk(src: Bitmap): Bitmap {
        val width = src.width
        val height = src.height
        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(width * height)
        src.getPixels(pixels, 0, width, 0, 0, width, height)

        for (i in pixels.indices) {
            val color = pixels[i]
            val a = (color shr 24) and 0xFF
            val r = (color shr 16) and 0xFF
            val g = (color shr 8) and 0xFF
            val b = color and 0xFF

            // Grayscale
            val gray = (0.299 * r + 0.587 * g + 0.114 * b).toInt()
            
            // High contrast manga threshold with midtone screen hatch area
            val finalColor = when {
                gray < 85 -> 0x1A // Deep clean black/ink
                gray < 160 -> {
                    // Simulating manga dot tones / diagonal lines based on screen address
                    val x = (i % width)
                    val y = (i / width)
                    if ((x + y) % 8 == 0 || (x - y) % 8 == 0) 0x1A else 0xEE
                }
                else -> 0xFC // Crisp white
            }

            pixels[i] = (a shl 24) or (finalColor shl 16) or (finalColor shl 8) or finalColor
        }
        output.setPixels(pixels, 0, width, 0, 0, width, height)
        return output
    }

    private fun applyPopArt(src: Bitmap): Bitmap {
        val width = src.width
        val height = src.height
        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(width * height)
        src.getPixels(pixels, 0, width, 0, 0, width, height)

        // Bold primary neon popping colors
        for (i in pixels.indices) {
            val color = pixels[i]
            val a = (color shr 24) and 0xFF
            val r = (color shr 16) and 0xFF
            val g = (color shr 8) and 0xFF
            val b = color and 0xFF

            val gray = (0.299 * r + 0.587 * g + 0.114 * b).toInt()

            val nr: Int
            val ng: Int
            val nb: Int

            if (gray < 80) {
                // Shadow colors (Deep retro indigo)
                nr = 30
                ng = 27
                nb = 75
            } else if (gray < 170) {
                // Midtone colors (Vaporwave magenta-orange)
                if (r > g && r > b) {
                    nr = 244; ng = 63; nb = 94 // hot pink
                } else {
                    nr = 249; ng = 115; nb = 22 // warm orange
                }
            } else {
                // Highlights (Bright yellow)
                nr = 253; ng = 224; nb = 71
            }

            pixels[i] = (a shl 24) or (nr shl 16) or (ng shl 8) or nb
        }
        output.setPixels(pixels, 0, width, 0, 0, width, height)
        return output
    }

    private fun applyCyberpunk(src: Bitmap): Bitmap {
        val width = src.width
        val height = src.height
        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(width * height)
        src.getPixels(pixels, 0, width, 0, 0, width, height)

        // Electro neon cyan and pink split
        for (i in pixels.indices) {
            val color = pixels[i]
            val a = (color shr 24) and 0xFF
            val r = (color shr 16) and 0xFF
            val g = (color shr 8) and 0xFF
            val b = color and 0xFF

            val gray = (0.299 * r + 0.587 * g + 0.114 * b).toInt()

            var nr = r
            var ng = g
            var nb = b

            if (gray < 128) {
                // Dark values styled with glowing cyber hot-pink
                nr = min(255, gray + 140)
                ng = max(0, gray - 50)
                nb = min(255, gray + 100)
            } else {
                // Highlight values styled with electric cyan-blue
                nr = max(0, gray - 80)
                ng = min(255, gray + 80)
                nb = min(255, gray + 120)
            }

            pixels[i] = (a shl 24) or (nr shl 16) or (ng shl 8) or nb
        }
        output.setPixels(pixels, 0, width, 0, 0, width, height)
        return output
    }

    private fun applySketch(src: Bitmap): Bitmap {
        val width = src.width
        val height = src.height
        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        
        // Use Android Paint/Canvas edge simulation for sketch filter
        val canvas = Canvas(output)
        val paint = Paint().apply { isAntiAlias = true }
        
        // First convert to gray color matrix
        val grayBmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val grayCanvas = Canvas(grayBmp)
        val ma = ColorMatrix().apply { setSaturation(0f) }
        val filter = ColorMatrixColorFilter(ma)
        val grayPaint = Paint().apply { colorFilter = filter }
        grayCanvas.drawBitmap(src, 0f, 0f, grayPaint)

        // Base background is paper white
        canvas.drawColor(0xFFF9FAFB.toInt())

        val pixels = IntArray(width * height)
        grayBmp.getPixels(pixels, 0, width, 0, 0, width, height)

        val outPixels = IntArray(width * height) { 0xFFFFFFFF.toInt() }

        // Simple Sobel-like edge detection for hand-drawn charcoal strokes
        val threshold = 12
        for (y in 1 until height - 1) {
            for (x in 1 until width - 1) {
                val idx = y * width + x
                
                // Fetch surrounding gray values
                val center = pixels[idx] and 0xFF
                val right = pixels[idx + 1] and 0xFF
                val bottom = pixels[idx + width] and 0xFF

                val diffX = kotlin.math.abs(center - right)
                val diffY = kotlin.math.abs(center - bottom)

                if (diffX + diffY > threshold) {
                    // Charcoal stroke
                    outPixels[idx] = 0xFF27272A.toInt()
                } else if ((x + y) % 16 == 0 && center < 130) {
                    // Gentle pencil diagonal shade hatch in dark regions
                    outPixels[idx] = 0xFF71717A.toInt()
                }
            }
        }

        output.setPixels(outPixels, 0, width, 0, 0, width, height)
        return output
    }
}
