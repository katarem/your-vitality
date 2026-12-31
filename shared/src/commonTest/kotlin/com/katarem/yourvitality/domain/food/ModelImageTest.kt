package com.katarem.yourvitality.domain.food

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ModelImageTest {
    @Test
    fun centerSquareOfALandscapePhotoKeepsItsMiddle() {
        assertEquals(ModelImage.Square(left = 500, top = 0, side = 3000), ModelImage.centerSquare(4000, 3000))
    }

    @Test
    fun centerSquareOfAPortraitPhotoKeepsItsMiddle() {
        assertEquals(ModelImage.Square(left = 0, top = 101, side = 1080), ModelImage.centerSquare(1080, 1283))
    }

    @Test
    fun centerSquareOfAnEmptyImageFails() {
        assertFailsWith<IllegalArgumentException> { ModelImage.centerSquare(0, 10) }
    }

    @Test
    fun argbPixelsBecomeRgbBytesInOrderWithoutAlpha() {
        val pixels = intArrayOf(0xFFFF0000.toInt(), 0x8000FF00.toInt(), 0x000000FF, 0xFF123456.toInt())

        val rgb = ModelImage.rgbBytes(pixels)

        assertContentEquals(
            byteArrayOf(-1, 0, 0, 0, -1, 0, 0, 0, -1, 0x12, 0x34, 0x56),
            rgb,
        )
    }

    @Test
    fun quantizesPixelsToTheInputRangeOfTheEverydayModel() {
        // EfficientNet-Lite2's input: black is -127/128 and white is 1.
        val quantized =
            ModelImage.quantizeCentered(byteArrayOf(0, 127, -1), scale = 0.012342923320829868f, zeroPoint = 125)

        assertContentEquals(byteArrayOf(45, 125, 206.toByte()), quantized)
    }

    @Test
    fun dequantizesUnsignedBytes() {
        // The food model's output: scale 1/256, zero point 0.
        val probabilities = ModelImage.dequantize(byteArrayOf(0, 64, -128, -1), scale = 0.00390625f, zeroPoint = 0)

        assertContentEquals(floatArrayOf(0f, 0.25f, 0.5f, 0.99609375f), probabilities)
    }
}
