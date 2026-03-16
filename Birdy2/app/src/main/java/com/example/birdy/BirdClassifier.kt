package com.example.birdy

import android.content.Context
import android.graphics.Bitmap
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import org.tensorflow.lite.support.image.TensorImage
import org.tensorflow.lite.support.image.ImageProcessor
import org.tensorflow.lite.support.common.ops.NormalizeOp
import org.tensorflow.lite.support.tensorbuffer.TensorBuffer
import java.io.FileInputStream
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import kotlin.math.exp

class BirdClassifier(context: Context, modelFileName: String = "model_unquant.tflite") {

    private val interpreter: Interpreter
    private val labels: List<String> by lazy {
        context.assets.open("labels.txt").bufferedReader().readLines()
    }

    private val inputSize = 224

    init {
        interpreter = Interpreter(loadModelFile(context, modelFileName))
    }

    private fun loadModelFile(context: Context, path: String): MappedByteBuffer {
        val fd = context.assets.openFd(path)
        val inputStream = FileInputStream(fd.fileDescriptor)
        val channel = inputStream.channel
        return channel.map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
    }

    fun classify(bitmap: Bitmap): Map<String, Float> {
        // Resize & load bitmap into TensorImage
        val resized = Bitmap.createScaledBitmap(bitmap, inputSize, inputSize, true)
        val tensorImage = TensorImage(DataType.FLOAT32)
        tensorImage.load(resized)

        // Normalize to exactly match typical TF training (0..1 float)
        val processor = ImageProcessor.Builder()
            .add(NormalizeOp(0f, 255f))
            .build()
        val processed = processor.process(tensorImage)

        // Output buffer
        val outputBuffer = TensorBuffer.createFixedSize(intArrayOf(1, labels.size), DataType.FLOAT32)

        // Run inference
        interpreter.run(processed.buffer, outputBuffer.buffer.rewind())

        // Apply softmax
        val rawScores = outputBuffer.floatArray
        val expScores = rawScores.map { exp(it.toDouble()) }
        val sum = expScores.sum()
        val softmax = expScores.map { (it / sum).toFloat() }

        val result = mutableMapOf<String, Float>()
        for (i in softmax.indices) {
            result[labels[i]] = softmax[i]
        }
        return result
    }

    fun close() {
        interpreter.close()
    }
}
