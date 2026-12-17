
package com.example.petcareaisys

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class MyPetsActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth
    private lateinit var petsContainer: LinearLayout
    private lateinit var tvEmptyPets: TextView

    private val darkBrown = Color.rgb(73, 53, 42)
    private val mediumBrown = Color.rgb(112, 69, 47)
    private val cream = Color.rgb(255, 249, 241)
    private val borderBeige = Color.rgb(220, 199, 177)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_my_pets)

        db = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        petsContainer = findViewById(R.id.petsContainer)
        tvEmptyPets = findViewById(R.id.tvEmptyPets)

        loadMyPets()
    }

    override fun onResume() {
        super.onResume()

        if (::petsContainer.isInitialized) {
            loadMyPets()
        }
    }

    private fun loadMyPets() {

        val currentUser = auth.currentUser

        if (currentUser == null) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        db.collection("users")
            .document(currentUser.uid)
            .collection("pets")
            .get()
            .addOnSuccessListener { documents ->

                petsContainer.removeAllViews()

                if (documents.isEmpty) {
                    tvEmptyPets.visibility = View.VISIBLE
                    return@addOnSuccessListener
                }

                tvEmptyPets.visibility = View.GONE

                for (document in documents) {

                    val petId = document.id
                    val petName = document.getString("petName") ?: "Unknown"
                    val petType = document.getString("petType") ?: "Unknown"
                    val breed = document.getString("breed") ?: "Not specified"
                    val age = document.get("age")?.toString() ?: "Not specified"
                    val gender = document.getString("gender") ?: "Not specified"

                    createPetCard(
                        petId,
                        petName,
                        petType,
                        breed,
                        age,
                        gender
                    )
                }
            }
            .addOnFailureListener {
                Toast.makeText(
                    this,
                    "Unable to load pets. Please try again.",
                    Toast.LENGTH_SHORT
                ).show()
            }
    }

    private fun createPetCard(
        petId: String,
        petName: String,
        petType: String,
        breed: String,
        age: String,
        gender: String
    ) {

        val isCat = petType.contains("cat", ignoreCase = true)

        val accentColor = Color.rgb(232, 218, 199)

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
            background = roundedBackground(
                Color.rgb(248, 240, 229),
                22,
                borderBeige,
                1
            )
            elevation = dp(3).toFloat()
        }

        val cardParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            bottomMargin = dp(19)
        }

        val topSection = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val imageFrame = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            background = roundedBackground(accentColor, 20)
            layoutParams = LinearLayout.LayoutParams(
                dp(112),
                dp(112)
            ).apply {
                marginEnd = dp(15)
            }
        }

        val petImage = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                dp(100),
                dp(100)
            )
            scaleType = ImageView.ScaleType.CENTER_CROP
            setImageResource(
                if (isCat) R.drawable.mycat
                else R.drawable.mydogg
            )
        }

        imageFrame.addView(petImage)

        val petInfo = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
        }

        val petNameView = TextView(this).apply {
            text = petName
            textSize = 21f
            setTextColor(darkBrown)
            setTypeface(null, Typeface.BOLD)
        }

        val typeBadge = TextView(this).apply {
            text = if (isCat) "CAT" else "DOG"
            textSize = 11f
            setTextColor(darkBrown)
            setTypeface(null, Typeface.BOLD)
            setPadding(dp(12), dp(6), dp(12), dp(6))
            background = roundedBackground(accentColor, 30)

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(8)
            }
        }

        val description = TextView(this).apply {
            text = "Your lovely companion"
            textSize = 11f
            setTextColor(Color.rgb(128, 99, 79))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(7)
            }
        }

        petInfo.addView(petNameView)
        petInfo.addView(typeBadge)
        petInfo.addView(description)

        topSection.addView(imageFrame)
        topSection.addView(petInfo)

        card.addView(topSection)

        val divider = View(this).apply {
            setBackgroundColor(borderBeige)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(1)
            ).apply {
                topMargin = dp(17)
                bottomMargin = dp(13)
            }
        }

        card.addView(divider)

        addDetail(card, "▣  Pet Type", petType)
        addDetail(card, "◇  Breed", breed)
        addDetail(card, "◷  Age", age)
        addDetail(card, "◉  Gender", gender)

        val buttonLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        val editButton = createActionButton(
            "Edit Pet",
            mediumBrown
        )

        val deleteButton = createActionButton(
            "Delete",
            Color.rgb(153, 104, 86)
        )

        editButton.layoutParams = LinearLayout.LayoutParams(
            0,
            dp(46),
            1f
        ).apply {
            marginEnd = dp(7)
        }

        deleteButton.layoutParams = LinearLayout.LayoutParams(
            0,
            dp(46),
            1f
        ).apply {
            marginStart = dp(7)
        }

        editButton.setOnClickListener {
            val intent = Intent(this, AddPetActivity::class.java)
            intent.putExtra("petId", petId)
            startActivity(intent)
        }

        deleteButton.setOnClickListener {
            showDeleteConfirmation(petId, petName)
        }

        buttonLayout.addView(editButton)
        buttonLayout.addView(deleteButton)

        card.addView(
            buttonLayout,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(17)
            }
        )

        petsContainer.addView(card, cardParams)
    }

    private fun addDetail(
        parent: LinearLayout,
        label: String,
        value: String
    ) {

        val detailRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = roundedBackground(
                cream,
                12,
                Color.rgb(239, 226, 210),
                1
            )
        }

        val labelView = TextView(this).apply {
            text = label
            textSize = 13f
            setTextColor(mediumBrown)
            setTypeface(null, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
        }

        val valueView = TextView(this).apply {
            text = value
            textSize = 13f
            setTextColor(darkBrown)
            gravity = Gravity.END
        }

        detailRow.addView(labelView)
        detailRow.addView(valueView)

        parent.addView(
            detailRow,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(7)
            }
        )
    }

    private fun createActionButton(
        text: String,
        color: Int
    ): Button {

        return Button(this).apply {
            this.text = text
            textSize = 13f
            setTextColor(Color.WHITE)
            setTypeface(null, Typeface.BOLD)
            isAllCaps = false
            background = roundedBackground(color, 14)
            stateListAnimator = null
            minHeight = 0
            minimumHeight = 0
            setPadding(dp(8), 0, dp(8), 0)
        }
    }

    private fun showDeleteConfirmation(
        petId: String,
        petName: String
    ) {

        AlertDialog.Builder(this)
            .setTitle("Delete Pet")
            .setMessage("Are you sure you want to delete $petName?")
            .setPositiveButton("Delete") { _, _ ->
                deletePet(petId)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun deletePet(petId: String) {

        val currentUser = auth.currentUser ?: return

        db.collection("users")
            .document(currentUser.uid)
            .collection("pets")
            .document(petId)
            .delete()
            .addOnSuccessListener {

                Toast.makeText(
                    this,
                    "Pet deleted successfully",
                    Toast.LENGTH_SHORT
                ).show()

                loadMyPets()
            }
            .addOnFailureListener {

                Toast.makeText(
                    this,
                    "Unable to delete pet",
                    Toast.LENGTH_SHORT
                ).show()
            }
    }

    private fun roundedBackground(
        color: Int,
        radius: Int,
        strokeColor: Int? = null,
        strokeWidth: Int = 0
    ): GradientDrawable {

        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()

            if (strokeColor != null) {
                setStroke(dp(strokeWidth), strokeColor)
            }
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
}
