
package com.example.petcareaisys

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONArray
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

class AIBreedActivity : AppCompatActivity() {

    private lateinit var imagePreview: ImageView
    private lateinit var petImageCard: FrameLayout
    private lateinit var txtBreedResult: TextView
    private lateinit var btnSelectImage: Button
    private lateinit var btnIdentifyBreed: Button

    private var interpreter: Interpreter? = null
    private var breedLabels: List<String> = emptyList()
    private var selectedBitmap: Bitmap? = null

    companion object {
        private const val IMAGE_SIZE = 224
    }

    private val brown = Color.rgb(73, 53, 42)
    private val maroon = Color.rgb(135, 77, 90)
    private val softMaroon = Color.rgb(241, 221, 224)
    private val border = Color.rgb(239, 222, 215)

    private val imagePicker =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->

            if (uri == null) return@registerForActivityResult

            try {
                contentResolver.openInputStream(uri)?.use { stream ->

                    val bitmap = BitmapFactory.decodeStream(stream)

                    if (bitmap != null) {
                        selectedBitmap = bitmap
                        imagePreview.setImageBitmap(bitmap)

                        txtBreedResult.text =
                            "Image selected successfully! 🐾\n\nTap Identify My Pet to start the AI analysis."
                    } else {
                        Toast.makeText(
                            this,
                            "Image could not be loaded.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            } catch (e: Exception) {
                Toast.makeText(
                    this,
                    "Could not open image: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ai_breed)

        imagePreview = findViewById(R.id.imagePreview)
        petImageCard = findViewById(R.id.petImageCard)
        txtBreedResult = findViewById(R.id.txtBreedResult)

        btnSelectImage = findViewById(R.id.btnSelectImage)
        btnIdentifyBreed = findViewById(R.id.btnIdentifyBreed)

        applyScreenDesign()

        btnSelectImage.setOnClickListener {
            imagePicker.launch("image/*")
        }

        btnIdentifyBreed.setOnClickListener {

            val bitmap = selectedBitmap

            if (bitmap == null) {
                Toast.makeText(
                    this,
                    "Please select your pet's photo first.",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                identifyBreed(bitmap)
            }
        }

        try {
            breedLabels = loadBreedLabels()
            interpreter = Interpreter(loadModelFile())

            txtBreedResult.text =
                "AI Breed Identification is ready! 🌟\n\nSelect your pet's photo to begin."

        } catch (e: Exception) {
            txtBreedResult.text =
                "Image selection is available, but the AI model could not load."

            Toast.makeText(
                this,
                "Model loading failed: ${e.message}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun applyScreenDesign() {

        petImageCard.background = roundedBackground(
            Color.rgb(244, 230, 222),
            25,
            border
        )
        petImageCard.clipToOutline = true

        imagePreview.background = roundedBackground(
            Color.rgb(244, 230, 222),
            21
        )
        imagePreview.clipToOutline = true

        txtBreedResult.background = roundedBackground(
            Color.WHITE,
            18,
            border
        )

        txtBreedResult.setPadding(
            dp(15),
            dp(14),
            dp(15),
            dp(14)
        )

        txtBreedResult.setLineSpacing(dp(5).toFloat(), 1f)

        styleButton(
            btnSelectImage,
            softMaroon,
            Color.rgb(113, 61, 74)
        )

        styleButton(
            btnIdentifyBreed,
            maroon,
            Color.WHITE
        )
    }

    private fun roundedBackground(
        fillColor: Int,
        radiusDp: Int,
        strokeColor: Int? = null
    ): GradientDrawable {

        return GradientDrawable().apply {
            setColor(fillColor)
            cornerRadius = dp(radiusDp).toFloat()

            if (strokeColor != null) {
                setStroke(dp(1), strokeColor)
            }
        }
    }

    private fun styleButton(
        button: Button,
        backgroundColor: Int,
        textColor: Int
    ) {
        button.background = roundedBackground(
            backgroundColor,
            16
        )

        button.backgroundTintList = null
        button.setTextColor(textColor)
        button.isAllCaps = false
        button.typeface = Typeface.DEFAULT_BOLD
        button.stateListAnimator = null
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    private fun loadModelFile(): ByteBuffer {

        val assetFileDescriptor =
            assets.openFd("pet_breed_model.tflite")

        return assetFileDescriptor.use { descriptor ->

            FileInputStream(descriptor.fileDescriptor).channel.use { channel ->

                channel.map(
                    FileChannel.MapMode.READ_ONLY,
                    descriptor.startOffset,
                    descriptor.declaredLength
                )
            }
        }
    }

    private fun loadBreedLabels(): List<String> {

        val json = assets.open("breed_labels.json")
            .bufferedReader()
            .use { it.readText() }

        val array = JSONArray(json)

        return List(array.length()) { index ->
            array.getString(index)
        }
    }

    private fun identifyBreed(bitmap: Bitmap) {

        val currentInterpreter = interpreter

        if (currentInterpreter == null || breedLabels.isEmpty()) {
            Toast.makeText(
                this,
                "AI model is not loaded. Please check model files.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        try {
            val resizedBitmap = resizeWithPadding(bitmap)

            val inputBuffer = ByteBuffer.allocateDirect(
                1 * IMAGE_SIZE * IMAGE_SIZE * 3 * 4
            ).order(ByteOrder.nativeOrder())

            for (y in 0 until IMAGE_SIZE) {
                for (x in 0 until IMAGE_SIZE) {

                    val pixel = resizedBitmap.getPixel(x, y)

                    inputBuffer.putFloat(
                        Color.red(pixel).toFloat() / 127.5f - 1.0f
                    )

                    inputBuffer.putFloat(
                        Color.green(pixel).toFloat() / 127.5f - 1.0f
                    )

                    inputBuffer.putFloat(
                        Color.blue(pixel).toFloat() / 127.5f - 1.0f
                    )
                }
            }

            inputBuffer.rewind()

            val output = Array(1) {
                FloatArray(breedLabels.size)
            }

            currentInterpreter.run(inputBuffer, output)

            val probabilities = output[0]

            val bestIndex = probabilities.indices.maxByOrNull {
                probabilities[it]
            } ?: return

            if (bestIndex !in breedLabels.indices) {
                throw Exception("Model output does not match breed labels.")
            }

            val breed = breedLabels[bestIndex]
            val confidence = probabilities[bestIndex] * 100f

            val species = if (isCatBreed(breed)) "Cat 🐱" else "Dog 🐶"

            txtBreedResult.text = """
                🐾  Species: $species

                🏅  Predicted Breed: ${breed.replace("_", " ")}

                📊  Confidence: ${String.format(Locale.getDefault(), "%.2f", confidence)}%

                ✨  Identification completed!
            """.trimIndent()

        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Prediction failed: ${e.message}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun resizeWithPadding(source: Bitmap): Bitmap {

        val scale = min(
            IMAGE_SIZE.toFloat() / source.width,
            IMAGE_SIZE.toFloat() / source.height
        )

        val newWidth = max(1, (source.width * scale).toInt())
        val newHeight = max(1, (source.height * scale).toInt())

        val resized = Bitmap.createScaledBitmap(
            source,
            newWidth,
            newHeight,
            true
        )

        val result = Bitmap.createBitmap(
            IMAGE_SIZE,
            IMAGE_SIZE,
            Bitmap.Config.ARGB_8888
        )

        val canvas = Canvas(result)
        canvas.drawColor(Color.BLACK)

        val left = (IMAGE_SIZE - newWidth) / 2f
        val top = (IMAGE_SIZE - newHeight) / 2f

        canvas.drawBitmap(resized, left, top, null)

        return result
    }

    private fun isCatBreed(breed: String): Boolean {

        val catBreeds = setOf(
            "Abyssinian",
            "Bengal",
            "Birman",
            "Bombay",
            "British_Shorthair",
            "Egyptian_Mau",
            "Maine_Coon",
            "Persian",
            "Ragdoll",
            "Russian_Blue",
            "Siamese",
            "Sphynx"
        )

        return breed in catBreeds
    }

    override fun onDestroy() {
        interpreter?.close()
        interpreter = null
        super.onDestroy()
    }
}
