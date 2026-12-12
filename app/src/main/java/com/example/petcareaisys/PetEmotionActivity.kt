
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

                        tvStatus.text =
                            "Your adorable pet is ready for its mood check! 🐾"

                        tvResult.text = "Your pet's mood will appear here!"
                        tvEmoji.text = "🐶"
                        tvConfidence.text = ""
                        tvTip.text = "Tap Analyze to discover what your pet's expression resembles."

                        scoreProgress.progress = 0

                        updateAnalyzeButton()

                    } else {
                        tvStatus.text = "Oops! We couldn't load this picture. Try another one."
                    }

                } catch (e: Exception) {
                    tvStatus.text = "Image error: ${e.message}"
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

        tvStatus.text = "Getting your little detective ready... 🐾"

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
                    tvStatus.text = "Yay! Your Pet Mood Detective is ready! ✨"
                    updateAnalyzeButton()
                }

            } catch (e: Exception) {

                runOnUiThread {
                    modelReady = false
                    tvStatus.text =
                        "Model loading failed: ${e.message}"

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
        tvResult.text = "Detecting your pet's expression..."
        tvConfidence.text = ""
        tvTip.text = "Our little AI detective is on the job! 🐾"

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

                val modelScore = scores[predictedIndex] * 100f
                val safeScore = modelScore.coerceIn(0f, 100f)

                runOnUiThread {

                    tvEmoji.text = getExpressionEmoji(predictedLabel)

                    tvResult.text = when (predictedLabel) {
                        "Happy" -> "Yay! Your Pet Looks Happy!"
                        "Angry" -> "Oops! Your Pet Looks Upset!"
                        "Relaxed" -> "Aww! Your Pet Looks Relaxed!"
                        "Sad" -> "Your Pet May Need Some Love!"
                        else -> "Expression Detected!"
                    }

                    tvConfidence.text = String.format(
                        Locale.US,
                        "AI Model Score: %.2f%%",
                        safeScore
                    )

                    scoreProgress.progress = safeScore.toInt()

                    tvStatus.text =
                        getExpressionMessage(predictedLabel)

                    tvTip.text =
                        getPetSuggestion(predictedLabel)
                }

            } catch (e: Exception) {

                runOnUiThread {

                    tvEmoji.text = "😿"
                    tvResult.text = "Oops! Something went wrong."
                    tvConfidence.text = ""
                    tvTip.text = "Please try selecting another pet image."
                    tvStatus.text = e.message ?: "Unknown error"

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
            "Happy" -> "😍"
            "Angry" -> "😠"
            "Relaxed" -> "😌"
            "Sad" -> "🥺"
            else -> "🐾"
        }
    }

    private fun getExpressionMessage(label: String): String {

        return when (label) {

            "Happy" ->
                "Yay! Your furry friend looks cheerful! " +
                        "This could be a lovely moment to enjoy together. 💚"

            "Angry" ->
                "Oops! Your pet's expression resembles the Angry category. " +
                        "A calm and peaceful environment may help. 🌿"

            "Relaxed" ->
                "Aww! Your little companion looks peaceful. " +
                        "Let them enjoy their cozy and comfortable moment. ☁️"

            "Sad" ->
                "Your little friend may need some extra attention. " +
                        "Take a moment to check their needs and surroundings. 💛"

            else ->
                "Your AI Pet Detective has completed its analysis! 🐾"
        }
    }

    private fun getPetSuggestion(label: String): String {

        return when (label) {

            "Happy" ->
                "🎾 Make their day even brighter! " +
                        "Try a fun play session, their favourite toy, " +
                        "or some gentle attention. Your little buddy deserves it!"

            "Angry" ->
                "🌸 Give your pet some breathing room. " +
                        "Reduce loud noises, avoid forcing interaction, " +
                        "and let them settle down comfortably."

            "Relaxed" ->
                "🛏️ Keep the peaceful vibes going! " +
                        "Offer a cozy resting spot, fresh water, " +
                        "and let your pet enjoy some quiet time."

            "Sad" ->
                "💕 A little extra care can make a difference. " +
                        "Check food, water and comfort, and spend some gentle time together. " +
                        "If unusual behavior continues, consider asking a vet."

            else ->
                "Keep observing your pet's expressions and overall body language! 🐾"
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
