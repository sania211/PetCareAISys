
package com.example.petcareaisys

import android.app.DatePickerDialog
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Calendar

class MedicalRecordsActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private lateinit var spMedicalPet: Spinner
    private lateinit var etVetName: EditText
    private lateinit var etVisitDate: EditText
    private lateinit var etVisitReason: EditText
    private lateinit var etDiagnosis: EditText
    private lateinit var etTreatment: EditText
    private lateinit var btnSaveMedicalRecord: Button
    private lateinit var tvNoMedicalRecords: TextView
    private lateinit var medicalRecordsContainer: LinearLayout

    private val petIds = mutableListOf<String>()
    private val petNames = mutableListOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_medical_records)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        spMedicalPet = findViewById(R.id.spMedicalPet)
        etVetName = findViewById(R.id.etVetName)
        etVisitDate = findViewById(R.id.etVisitDate)
        etVisitReason = findViewById(R.id.etVisitReason)
        etDiagnosis = findViewById(R.id.etDiagnosis)
        etTreatment = findViewById(R.id.etTreatment)
        btnSaveMedicalRecord = findViewById(R.id.btnSaveMedicalRecord)
        tvNoMedicalRecords = findViewById(R.id.tvNoMedicalRecords)
        medicalRecordsContainer = findViewById(R.id.medicalRecordsContainer)

        etVisitDate.setOnClickListener {
            showDatePicker()
        }

        spMedicalPet.onItemSelectedListener =
            object : android.widget.AdapterView.OnItemSelectedListener {

                override fun onItemSelected(
                    parent: android.widget.AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    if (petIds.isNotEmpty() && position < petIds.size) {
                        loadMedicalHistory(petIds[position])
                    }
                }

                override fun onNothingSelected(
                    parent: android.widget.AdapterView<*>?
                ) {}
            }

        btnSaveMedicalRecord.setOnClickListener {
            saveMedicalRecord()
        }

        loadPets()
    }

    private fun loadPets() {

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

                petIds.clear()
                petNames.clear()

                for (document in documents) {
                    petIds.add(document.id)
                    petNames.add(document.getString("petName") ?: "Unknown Pet")
                }

                if (petNames.isEmpty()) {
                    petNames.add("No pets available")
                    btnSaveMedicalRecord.isEnabled = false
                    tvNoMedicalRecords.text = "Please add a pet first."
                    tvNoMedicalRecords.visibility = View.VISIBLE
                }

                val adapter = ArrayAdapter(
                    this,
                    android.R.layout.simple_spinner_item,
                    petNames
                )

                adapter.setDropDownViewResource(
                    android.R.layout.simple_spinner_dropdown_item
                )

                spMedicalPet.adapter = adapter
            }
            .addOnFailureListener { exception ->
                Toast.makeText(
                    this,
                    "Failed to load pets: ${exception.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun showDatePicker() {

        val calendar = Calendar.getInstance()

        DatePickerDialog(
            this,
            { _, year, month, day ->

                val selectedDate = String.format(
                    java.util.Locale.US,
                    "%04d-%02d-%02d",
                    year,
                    month + 1,
                    day
                )

                etVisitDate.setText(selectedDate)
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun saveMedicalRecord() {

        val currentUser = auth.currentUser

        if (currentUser == null) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show()
            return
        }

        val position = spMedicalPet.selectedItemPosition

        if (petIds.isEmpty() || position !in petIds.indices) {
            Toast.makeText(this, "Please add a pet first", Toast.LENGTH_SHORT).show()
            return
        }

        val vetName = etVetName.text.toString().trim()
        val visitDate = etVisitDate.text.toString().trim()
        val visitReason = etVisitReason.text.toString().trim()
        val diagnosis = etDiagnosis.text.toString().trim()
        val treatment = etTreatment.text.toString().trim()

        if (vetName.isEmpty()) {
            etVetName.error = "Enter doctor name"
            return
        }

        if (visitDate.isEmpty()) {
            etVisitDate.error = "Select visit date"
            return
        }

        if (visitReason.isEmpty()) {
            etVisitReason.error = "Enter visit reason"
            return
        }

        if (diagnosis.isEmpty()) {
            etDiagnosis.error = "Enter diagnosis"
            return
        }

        if (treatment.isEmpty()) {
            etTreatment.error = "Enter treatment details"
            return
        }

        val selectedPetId = petIds[position]

        val medicalData = hashMapOf<String, Any>(
            "vetName" to vetName,
            "visitDate" to visitDate,
            "visitReason" to visitReason,
            "diagnosis" to diagnosis,
            "treatment" to treatment,
            "createdAt" to FieldValue.serverTimestamp()
        )

        btnSaveMedicalRecord.isEnabled = false

        db.collection("users")
            .document(currentUser.uid)
            .collection("pets")
            .document(selectedPetId)
            .collection("medicalRecords")
            .add(medicalData)
            .addOnSuccessListener {

                Toast.makeText(
                    this,
                    "Medical record saved successfully!",
                    Toast.LENGTH_SHORT
                ).show()

                etVetName.text.clear()
                etVisitDate.text.clear()
                etVisitReason.text.clear()
                etDiagnosis.text.clear()
                etTreatment.text.clear()

                loadMedicalHistory(selectedPetId)
                btnSaveMedicalRecord.isEnabled = true
            }
            .addOnFailureListener { exception ->

                btnSaveMedicalRecord.isEnabled = true

                Toast.makeText(
                    this,
                    "Failed to save: ${exception.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun loadMedicalHistory(petId: String) {

        val currentUser = auth.currentUser ?: return

        medicalRecordsContainer.removeAllViews()

        db.collection("users")
            .document(currentUser.uid)
            .collection("pets")
            .document(petId)
            .collection("medicalRecords")
            .get()
            .addOnSuccessListener { documents ->

                medicalRecordsContainer.removeAllViews()

                if (documents.isEmpty) {
                    tvNoMedicalRecords.visibility = View.VISIBLE
                    return@addOnSuccessListener
                }

                tvNoMedicalRecords.visibility = View.GONE

                for (document in documents) {

                    val vetName = document.getString("vetName") ?: ""
                    val visitDate = document.getString("visitDate") ?: ""
                    val visitReason = document.getString("visitReason") ?: ""
                    val diagnosis = document.getString("diagnosis") ?: ""
                    val treatment = document.getString("treatment") ?: ""

                    val recordCard = TextView(this).apply {

                        text = "Medical Visit\n\n" +
                                "Doctor: $vetName\n" +
                                "Date: $visitDate\n" +
                                "Reason: $visitReason\n" +
                                "Diagnosis: $diagnosis\n" +
                                "Treatment: $treatment"

                        textSize = 15f
                        setTextColor(Color.rgb(38, 58, 48))
                        setPadding(22, 22, 22, 22)

                        background = GradientDrawable().apply {
                            setColor(Color.WHITE)
                            cornerRadius = 20f
                            setStroke(2, Color.rgb(40, 116, 81))
                        }

                        val params = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        )

                        params.setMargins(0, 0, 0, 18)
                        layoutParams = params
                    }

                    medicalRecordsContainer.addView(recordCard)
                }
            }
            .addOnFailureListener { exception ->
                Toast.makeText(
                    this,
                    "Failed to load history: ${exception.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }
}
