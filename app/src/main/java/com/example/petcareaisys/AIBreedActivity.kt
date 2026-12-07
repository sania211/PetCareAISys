
package com.example.petcareaisys

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONArray
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import kotlin.math.max
import kotlin.math.min

class AIBreedActivity : AppCompatActivity() {

    private lateinit var imagePreview: ImageView
    private lateinit var txtBreedResult: TextView
    private lateinit var interpreter: Interpreter
    private lateinit var breedLabels: List<String>

    private var selectedBitmap: Bitmap? = null

    companion object {
        private const val IMAGE_SIZE = 224
        private const val PICK_IMAGE_REQUEST = 100
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ai_breed)

        imagePreview = findViewById(R.id.imagePreview)
        txtBreedResult = findViewById(R.id.txtBreedResult)

        val btnSelectImage = findViewById<Button>(R.id.btnSelectImage)
        val btnIdentifyBreed = findViewById<Button>(R.id.btnIdentifyBreed)

        try {
            breedLabels = loadBreedLabels()
            interpreter = Interpreter(loadModelFile())
        } catch (e: Exception) {
            Toast.makeText(
                this,
                "AI model could not be loaded: ${e.message}",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        btnSelectImage.setOnClickListener {
            val intent = Intent(Intent.ACTION_GET_CONTENT)
            intent.type = "image/*"
            startActivityForResult(intent, PICK_IMAGE_REQUEST)
        }

        btnIdentifyBreed.setOnClickListener {
            val bitmap = selectedBitmap

            if (bitmap == null) {
                Toast.makeText(
                    this,
                    "Please select a pet image first",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                identifyBreed(bitmap)
            }
        }
    }

    private fun loadModelFile(): ByteBuffer {
        val fileDescriptor = assets.openFd("pet_breed_model.tflite")
        val inputStream = FileInputStream(fileDescriptor.fileDescriptor)
        val fileChannel = inputStream.channel

        return fileChannel.map(
            FileChannel.MapMode.READ_ONLY,
            fileDescriptor.startOffset,
            fileDescriptor.declaredLength
        )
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

    @Deprecated("Use of startActivityForResult for image selection")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == PICK_IMAGE_REQUEST &&
            resultCode == Activity.RESULT_OK
        ) {
            val uri = data?.data ?: return

            try {
                contentResolver.openInputStream(uri)?.use { stream ->
                    val bitmap = BitmapFactory.decodeStream(stream)

                    if (bitmap != null) {
                        selectedBitmap = bitmap
                        imagePreview.setImageBitmap(bitmap)
                        txtBreedResult.text =
                            "Image selected. Tap Identify Breed."
                    }
                }
            } catch (e: Exception) {
                Toast.makeText(
                    this,
                    "Could not open selected image",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun identifyBreed(bitmap: Bitmap) {
        try {
            val resizedBitmap = resizeWithPadding(bitmap)

            val inputBuffer = ByteBuffer.allocateDirect(
                1 * IMAGE_SIZE * IMAGE_SIZE * 3 * 4
            ).order(ByteOrder.nativeOrder())

            for (y in 0 until IMAGE_SIZE) {
                for (x in 0 until IMAGE_SIZE) {
                    val pixel = resizedBitmap.getPixel(x, y)

                    val red = Color.red(pixel)
                    val green = Color.green(pixel)
                    val blue = Color.blue(pixel)

                    inputBuffer.putFloat(red / 127.5f - 1f)
                    inputBuffer.putFloat(green / 127.5f - 1f)
                    inputBuffer.putFloat(blue / 127.5f - 1f)
                }
            }

            inputBuffer.rewind()

            val output = Array(1) { FloatArray(breedLabels.size) }

            interpreter.run(inputBuffer, output)

            val probabilities = output[0]
            val bestIndex = probabilities.indices.maxByOrNull {
                probabilities[it]
            } ?: return

            val breed = breedLabels[bestIndex]
            val confidence = probabilities[bestIndex] * 100f

            val species = if (isCatBreed(breed)) "Cat" else "Dog"

            txtBreedResult.text = """
                Species: $species

                Predicted Breed: $breed

                Confidence: ${"%.2f".format(confidence)}%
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

        val canvas = android.graphics.Canvas(result)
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
        if (::interpreter.isInitialized) {
            interpreter.close()
        }
        super.onDestroy()
    }
}
