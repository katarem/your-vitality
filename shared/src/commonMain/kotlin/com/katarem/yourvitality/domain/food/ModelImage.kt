package com.katarem.yourvitality.domain.food

import kotlin.math.roundToInt

/** The pure steps that turn a photo into the model input and the model output into probabilities. */
object ModelImage {
    private const val BYTES_PER_PIXEL = 3
    private const val RED_SHIFT = 16
    private const val GREEN_SHIFT = 8
    private const val CHANNEL_MASK = 0xFF
    private const val CHANNEL_MEAN = 127f
    private const val CHANNEL_DEVIATION = 128f

    /** The largest centered square of a [width] x [height] image, which the model sees without distortion. */
    fun centerSquare(
        width: Int,
        height: Int,
    ): Square {
        require(width > 0 && height > 0) { "Empty image: $width x $height" }
        val side = minOf(width, height)
        return Square(left = (width - side) / 2, top = (height - side) / 2, side = side)
    }

    /** Packed ARGB pixels (as Android returns them) to RGB bytes, three per pixel in the same order; no alpha. */
    fun rgbBytes(argbPixels: IntArray): ByteArray {
        val rgb = ByteArray(argbPixels.size * BYTES_PER_PIXEL)
        argbPixels.forEachIndexed { index, pixel ->
            val offset = index * BYTES_PER_PIXEL
            rgb[offset] = (pixel shr RED_SHIFT and CHANNEL_MASK).toByte()
            rgb[offset + 1] = (pixel shr GREEN_SHIFT and CHANNEL_MASK).toByte()
            rgb[offset + 2] = (pixel and CHANNEL_MASK).toByte()
        }
        return rgb
    }

    /**
     * Quantizes RGB bytes for a model trained on channels from -1 to 1 whose input tensor holds unsigned 8-bit values:
     * quantized = channel value / [scale] + [zeroPoint].
     */
    fun quantizeCentered(
        rgb: ByteArray,
        scale: Float,
        zeroPoint: Int,
    ): ByteArray {
        val quantizedByChannel =
            ByteArray(CHANNEL_MASK + 1) { channel ->
                val centered = (channel - CHANNEL_MEAN) / CHANNEL_DEVIATION
                ((centered / scale).roundToInt() + zeroPoint).coerceIn(0, CHANNEL_MASK).toByte()
            }
        return ByteArray(rgb.size) { index -> quantizedByChannel[rgb[index].toInt() and CHANNEL_MASK] }
    }

    /** Dequantizes unsigned 8-bit model outputs: real value = scale x (quantized - zeroPoint). */
    fun dequantize(
        quantized: ByteArray,
        scale: Float,
        zeroPoint: Int,
    ): FloatArray =
        FloatArray(quantized.size) { index ->
            scale *
                ((quantized[index].toInt() and CHANNEL_MASK) - zeroPoint)
        }

    data class Square(
        val left: Int,
        val top: Int,
        val side: Int,
    )
}
