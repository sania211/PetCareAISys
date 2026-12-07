
package com.example.petcareaisys

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

class AddPetActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private lateinit var etPetName: EditText
    private lateinit var spPetType: Spinner
    private lateinit var etPetBreed: EditText
    private lateinit var etPetAge: EditText
    private lateinit var spPetGender: Spinner
    private lateinit var btnSavePet: Button

    private var petId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_pet)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        etPetName = findViewById(R.id.etPetName)
        spPetType = findViewById(R.id.spPetType)
        etPetBreed = findViewById(R.id.etPetBreed)
        etPetAge = findViewById(R.id.etPetAge)
        spPetGender = findViewById(R.id.spPetGender)
        btnSavePet = findViewById(R.id.btnSavePet)

        petId = intent.getStringExtra("petId")

        if (petId != null) {
            btnSavePet.text = "Update Pet"
            loadPetDetails()
        }

        btnSavePet.setOnClickListener {
            saveOrUpdatePet()
        }
    }

    private fun loadPetDetails() {
        val currentUser = auth.currentUser ?: return
        val id = petId ?: return

        db.collection("users")
            .document(currentUser.uid)
            .collection("pets")
            .document(id)
            .get()
            .addOnSuccessListener { document ->

                if (document.exists()) {
                    etPetName.setText(document.getString("petName") ?: "")
                    etPetBreed.setText(document.getString("breed") ?: "")
                    etPetAge.setText(document.get("age")?.toString() ?: "")

                    val petType = document.getString("petType") ?: ""
                    val petGender = document.getString("gender") ?: ""

                    setSpinnerSelection(spPetType, petType)
                    setSpinnerSelection(spPetGender, petGender)
                } else {
                    Toast.makeText(
                        this,
                        "Pet record not found",
                        Toast.LENGTH_SHORT
                    ).show()
                    finish()
                }
            }
            .addOnFailureListener { exception ->
                Toast.makeText(
                    this,
                    "Failed to load pet: ${exception.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun setSpinnerSelection(spinner: Spinner, value: String) {
        val adapter = spinner.adapter

        for (i in 0 until adapter.count) {
            if (adapter.getItem(i).toString() == value) {
                spinner.setSelection(i)
                return
            }
        }
    }

    private fun saveOrUpdatePet() {

        val petName = etPetName.text.toString().trim()
        val petType = spPetType.selectedItem.toString()
        val petBreed = etPetBreed.text.toString().trim()
        val petAgeText = etPetAge.text.toString().trim()
        val petGender = spPetGender.selectedItem.toString()

        if (petName.isEmpty()) {
            etPetName.error = "Please enter pet name"
            return
        }

        if (spPetType.selectedItemPosition == 0) {
            Toast.makeText(this, "Please select pet type", Toast.LENGTH_SHORT).show()
            return
        }

        if (petBreed.isEmpty()) {
            etPetBreed.error = "Please enter breed"
            return
        }

        if (petAgeText.isEmpty()) {
            etPetAge.error = "Please enter pet age"
            return
        }

        val petAge = petAgeText.toDoubleOrNull()

        if (petAge == null || !petAge.isFinite() || petAge < 0) {
            etPetAge.error = "Please enter a valid age"
            return
        }

        if (spPetGender.selectedItemPosition == 0) {
            Toast.makeText(this, "Please select gender", Toast.LENGTH_SHORT).show()
            return
        }

        val currentUser = auth.currentUser

        if (currentUser == null) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show()
            return
        }

        val petData = hashMapOf<String, Any>(
            "petName" to petName,
            "petType" to petType,
            "breed" to petBreed,
            "age" to petAge,
            "gender" to petGender
        )

        btnSavePet.isEnabled = false

        val petsCollection = db.collection("users")
            .document(currentUser.uid)
            .collection("pets")

        if (petId == null) {

            petData["createdAt"] = FieldValue.serverTimestamp()

            petsCollection
                .add(petData)
                .addOnSuccessListener {
                    Toast.makeText(
                        this,
                        "Pet saved successfully!",
                        Toast.LENGTH_SHORT
                    ).show()
                    finish()
                }
                .addOnFailureListener { exception ->
                    handleSaveError(exception.message)
                }

        } else {

            petsCollection
                .document(petId!!)
                .update(petData)
                .addOnSuccessListener {
                    Toast.makeText(
                        this,
                        "Pet updated successfully!",
                        Toast.LENGTH_SHORT
                    ).show()
                    finish()
                }
                .addOnFailureListener { exception ->
                    handleSaveError(exception.message)
                }
        }
    }

    private fun handleSaveError(message: String?) {
        btnSavePet.isEnabled = true

        Toast.makeText(
            this,
            "Operation failed: $message",
            Toast.LENGTH_LONG
        ).show()
    }
}
