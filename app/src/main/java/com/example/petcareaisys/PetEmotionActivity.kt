
package com.example.petcareaisys

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import org.tensorflow.lite.Interpreter
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import java.util.concurrent.Executors

class PetEmotionActivity : AppCompatActivity() {

    private lateinit var imagePreview: ImageView
    private lateinit var btnSelectImage: Button
    private lateinit var btnAnalyze: Button
    private lateinit var progressBar: ProgressBar
    private lateinit var tvResult: TextView
    private lateinit var tvConfidence: TextView
    private lateinit var tvStatus: TextView
    private lateinit var tvEmoji: TextView
    private lateinit var tvTip: TextView
    private lateinit var scoreProgress: ProgressBar

    private var selectedBitmap: Bitmap? = null
    private var modelReady = false
    private var interpreter: Interpreter? = null

    private val executor = Executors.newSingleThreadExecutor()

    private val labels = arrayOf(
        "Angry",
        "Happy",
        "Relaxed",
        "Sad"
    )

    private val imagePicker =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->

            if (uri != null) {
                try {
                    val bitmap = contentResolver.openInputStream(uri)?.use {
                        BitmapFactory.decodeStream(it)
                    }

                    if (bitmap != null) {
                        selectedBitmap = bitmap
                        imagePreview.setImageBitmap(bitmap)

                        tvResult.text = "Ready to analyze"
                        tvEmoji.text = "🐾"
                        tvConfidence.text = ""
                        tvStatus.text = "Photo selected."
                        tvTip.text = "💡 Tap Analyze Emotion."

                        scoreProgress.progress = 0

                        updateAnalyzeButton()

                    } else {
                        tvStatus.text = "Could not load image."
                    }

                } catch (e: Exception) {
                    tvStatus.text = "Image could not be opened."
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pet_emotion)

        imagePreview = findViewById(R.id.imagePreview)
        btnSelectImage = findViewById(R.id.btnSelectImage)
        btnAnalyze = findViewById(R.id.btnAnalyze)
        progressBar = findViewById(R.id.progressBar)

        tvResult = findViewById(R.id.tvResult)
        tvConfidence = findViewById(R.id.tvConfidence)
        tvStatus = findViewById(R.id.tvStatus)
        tvEmoji = findViewById(R.id.tvEmoji)
        tvTip = findViewById(R.id.tvTip)

        scoreProgress = findViewById(R.id.scoreProgress)

        btnAnalyze.isEnabled = false

        btnSelectImage.setOnClickListener {
            imagePicker.launch("image/*")
        }

        btnAnalyze.setOnClickListener {
            analyzePetImage()
        }

        loadAIModel()
    }

    private fun loadAIModel() {

        tvStatus.text = "Loading AI model..."

        executor.execute {

            try {
                val modelBytes = assets.open("pet_emotion.tflite").use {
                    it.readBytes()
                }

                val modelBuffer = ByteBuffer
                    .allocateDirect(modelBytes.size)
                    .order(ByteOrder.nativeOrder())

                modelBuffer.put(modelBytes)
                modelBuffer.rewind()

                val loadedInterpreter = Interpreter(modelBuffer)

                interpreter = loadedInterpreter

                runOnUiThread {
                    modelReady = true
                    tvStatus.text = "AI model ready."
                    updateAnalyzeButton()
                }

            } catch (e: Exception) {

                runOnUiThread {
                    modelReady = false
                    tvStatus.text = "AI model could not load."
                    updateAnalyzeButton()
                }
            }
        }
    }

    private fun updateAnalyzeButton() {
        btnAnalyze.isEnabled = modelReady && selectedBitmap != null
    }

    private fun analyzePetImage() {

        val bitmap = selectedBitmap ?: return

        btnAnalyze.isEnabled = false
        btnSelectImage.isEnabled = false

        progressBar.visibility = View.VISIBLE

        tvEmoji.text = "🔍"
        tvResult.text = "Analyzing..."
        tvConfidence.text = ""
        tvStatus.text = "Please wait."
        tvTip.text = "💡 Checking your pet's expression."

        scoreProgress.progress = 0

        executor.execute {

            try {
                val inputBuffer = bitmapToInput(bitmap)

                val output = Array(1) {
                    FloatArray(4)
                }

                interpreter?.run(inputBuffer, output)
                    ?: throw IllegalStateException("AI model is not loaded.")

                val scores = output[0]

                val predictedIndex = scores.indices.maxByOrNull {
                    scores[it]
                } ?: 0

                val predictedLabel = labels[predictedIndex]

                val safeScore = (scores[predictedIndex] * 100f)
                    .coerceIn(0f, 100f)

                runOnUiThread {

                    tvEmoji.text = getExpressionEmoji(predictedLabel)

                    tvResult.text = predictedLabel

                    tvConfidence.text = String.format(
                        Locale.US,
                        "AI Score: %.1f%%",
                        safeScore
                    )

                    scoreProgress.progress = safeScore.toInt()

                    tvStatus.text = getExpressionMessage(predictedLabel)

                    tvTip.text = getPetSuggestion(predictedLabel)
                }

            } catch (e: Exception) {

                runOnUiThread {
                    tvEmoji.text = "🐾"
                    tvResult.text = "Analysis failed"
                    tvConfidence.text = ""
                    tvTip.text = "💡 Please try another photo."
                    tvStatus.text = "Could not analyze image."
                    scoreProgress.progress = 0
                }

            } finally {

                runOnUiThread {
                    progressBar.visibility = View.GONE
                    btnSelectImage.isEnabled = true
                    updateAnalyzeButton()
                }
            }
        }
    }

    private fun getExpressionEmoji(label: String): String {
        return when (label) {
            "Happy" -> "😊"
            "Angry" -> "😠"
            "Relaxed" -> "😌"
            "Sad" -> "🥺"
            else -> "🐾"
        }
    }

    private fun getExpressionMessage(label: String): String {
        return when (label) {
            "Happy" -> "Looks cheerful!"
            "Angry" -> "Expression appears tense."
            "Relaxed" -> "Looks calm and relaxed."
            "Sad" -> "May need some extra attention."
            else -> "Expression analyzed."
        }
    }

    private fun getPetSuggestion(label: String): String {
        return when (label) {

            "Happy" ->
                "💡 Enjoy a little playtime together."

            "Angry" ->
                "💡 Give your pet some quiet space."

            "Relaxed" ->
                "💡 Keep a comfortable resting spot."

            "Sad" ->
                "💡 Check comfort, food and water."

            else ->
                "💡 Observe your pet's overall behavior."
        }
    }

    private fun bitmapToInput(bitmap: Bitmap): ByteBuffer {

        val resizedBitmap = Bitmap.createScaledBitmap(
            bitmap,
            224,
            224,
            true
        )

        val inputBuffer = ByteBuffer.allocateDirect(
            1 * 224 * 224 * 3 * 4
        ).order(ByteOrder.nativeOrder())

        for (y in 0 until 224) {
            for (x in 0 until 224) {

                val pixel = resizedBitmap.getPixel(x, y)

                inputBuffer.putFloat(Color.red(pixel) / 255.0f)
                inputBuffer.putFloat(Color.green(pixel) / 255.0f)
                inputBuffer.putFloat(Color.blue(pixel) / 255.0f)
            }
        }

        inputBuffer.rewind()

        return inputBuffer
    }

    override fun onDestroy() {
        super.onDestroy()

        executor.execute {
            interpreter?.close()
            interpreter = null
        }

        executor.shutdown()
    }
}
