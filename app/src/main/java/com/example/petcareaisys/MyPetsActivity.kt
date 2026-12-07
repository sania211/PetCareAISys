
package com.example.petcareaisys

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.widget.Button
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
        loadMyPets()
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

                    val card = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(24, 24, 24, 24)

                        background = GradientDrawable().apply {
                            setColor(Color.WHITE)
                            cornerRadius = 24f
                            setStroke(2, Color.rgb(40, 116, 81))
                        }

                        val params = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        )
                        params.setMargins(0, 0, 0, 20)
                        layoutParams = params
                    }

                    val petDetails = TextView(this).apply {
                        text = "🐾 $petName\n\n" +
                                "Pet Type: $petType\n" +
                                "Breed: $breed\n" +
                                "Age: $age years\n" +
                                "Gender: $gender"

                        textSize = 16f
                        setTextColor(Color.rgb(38, 58, 48))
                        typeface = Typeface.DEFAULT
                        setLineSpacing(5f, 1f)
                    }

                    card.addView(petDetails)

                    val buttonLayout = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL
                    }

                    val editButton = Button(this).apply {
                        text = "Edit"
                        setTextColor(Color.WHITE)
                        setBackgroundTintList(
                            android.content.res.ColorStateList.valueOf(
                                Color.rgb(40, 116, 81)
                            )
                        )
                    }

                    val deleteButton = Button(this).apply {
                        text = "Delete"
                        setTextColor(Color.WHITE)
                        setBackgroundTintList(
                            android.content.res.ColorStateList.valueOf(
                                Color.rgb(190, 65, 65)
                            )
                        )
                    }

                    val buttonParams = LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1f
                    )
                    buttonParams.setMargins(6, 16, 6, 0)

                    buttonLayout.addView(editButton, buttonParams)
                    buttonLayout.addView(deleteButton, buttonParams)

                    card.addView(buttonLayout)
                    petsContainer.addView(card)

                    editButton.setOnClickListener {
                        val intent = Intent(this, AddPetActivity::class.java)
                        intent.putExtra("petId", petId)
                        startActivity(intent)
                    }

                    deleteButton.setOnClickListener {
                        showDeleteConfirmation(petId, petName)
                    }
                }
            }
            .addOnFailureListener { exception ->
                Toast.makeText(
                    this,
                    "Failed to load pets: ${exception.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun showDeleteConfirmation(petId: String, petName: String) {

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
                    "Pet deleted successfully!",
                    Toast.LENGTH_SHORT
                ).show()

                loadMyPets()
            }
            .addOnFailureListener { exception ->
                Toast.makeText(
                    this,
                    "Failed to delete pet: ${exception.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }
}
