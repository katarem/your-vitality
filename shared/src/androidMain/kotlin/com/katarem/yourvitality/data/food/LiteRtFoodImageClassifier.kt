package com.katarem.yourvitality.data.food

import android.content.Context
import com.katarem.yourvitality.domain.food.FoodImageClassifier
import com.katarem.yourvitality.domain.food.ModelImage
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel

/**
 * Runs a bundled [model] with LiteRT. The model is memory-mapped from the APK assets (stored uncompressed, see
 * `noCompress` in the app build) on the first image and kept open for the life of the app; nothing about it is
 * resolved before then, so the meal form never depends on it.
 */
class LiteRtFoodImageClassifier(
    private val context: Context,
    private val model: BundledFoodModel,
) : FoodImageClassifier {
    private val interpreter: Interpreter by lazy {
        Interpreter(mapModel(), Interpreter.Options().setNumThreads(THREADS)).also(::checkModelShape)
    }

    override val inputSize: Int = model.inputSize

    override fun classify(rgb: ByteArray): FloatArray {
        require(rgb.size == inputSize * inputSize * CHANNELS) { "Expected a $inputSize px RGB image" }
        val input = ByteBuffer.allocateDirect(rgb.size).order(ByteOrder.nativeOrder()).put(toModelInput(rgb))
        input.rewind()
        val outputTensor = interpreter.getOutputTensor(0)
        val output = Array(1) { ByteArray(outputTensor.numElements()) }
        interpreter.run(input, output)
        val quantization = outputTensor.quantizationParams()
        return ModelImage.dequantize(output[0], quantization.scale, quantization.zeroPoint)
    }

    private fun toModelInput(rgb: ByteArray): ByteArray =
        if (model.takesRawPixels) {
            rgb
        } else {
            val quantization = interpreter.getInputTensor(0).quantizationParams()
            ModelImage.quantizeCentered(rgb, quantization.scale, quantization.zeroPoint)
        }

    private fun mapModel(): MappedByteBuffer =
        context.assets.openFd(model.assetPath()).use { descriptor ->
            FileInputStream(descriptor.fileDescriptor).channel.use { channel ->
                channel.map(FileChannel.MapMode.READ_ONLY, descriptor.startOffset, descriptor.declaredLength)
            }
        }

    private fun checkModelShape(interpreter: Interpreter) {
        val input = interpreter.getInputTensor(0)
        check(input.shape().contentEquals(intArrayOf(1, inputSize, inputSize, CHANNELS))) {
            "Unexpected food model input shape ${input.shape().contentToString()}"
        }
        check(input.dataType() == DataType.UINT8 && interpreter.getOutputTensor(0).dataType() == DataType.UINT8) {
            "The food model must take and return unsigned 8-bit values"
        }
    }

    private companion object {
        const val CHANNELS = 3
        const val THREADS = 2
    }
}
