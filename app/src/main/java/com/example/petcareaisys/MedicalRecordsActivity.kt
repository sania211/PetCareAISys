
package com.example.petcareaisys

import android.app.DatePickerDialog
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.AdapterView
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
import java.util.Locale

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

    private val brown = Color.rgb(73, 53, 42)
    private val darkBrown = Color.rgb(59, 38, 24)
    private val mutedBrown = Color.rgb(128, 99, 79)
    private val cream = Color.rgb(248, 240, 229)
    private val beige = Color.rgb(245, 237, 226)
    private val softSage = Color.rgb(232, 239, 229)
    private val borderBrown = Color.rgb(220, 199, 177)

    private var historyRequestNumber = 0
    private var petsRequestNumber = 0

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

        // Force the Save button to remain dark brown.
        btnSaveMedicalRecord.backgroundTintList =
            ColorStateList.valueOf(darkBrown)
        btnSaveMedicalRecord.setTextColor(Color.rgb(255, 245, 233))

        etVisitDate.setOnClickListener {
            showDatePicker()
        }

        spMedicalPet.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {

                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    if (position in petIds.indices) {
                        loadMedicalHistory(petIds[position])
                    }
                }

                override fun onNothingSelected(parent: AdapterView<*>?) {}
            }

        btnSaveMedicalRecord.setOnClickListener {
            saveMedicalRecord()
        }
    }

    override fun onResume() {
        super.onResume()
        loadPets()
    }

    private fun loadPets() {
        val currentUser = auth.currentUser

        if (currentUser == null) {
            Toast.makeText(
                this,
                "Please login first",
                Toast.LENGTH_SHORT
            ).show()
            finish()
            return
        }

        val requestNumber = ++petsRequestNumber
        btnSaveMedicalRecord.isEnabled = false

        db.collection("users")
            .document(currentUser.uid)
            .collection("pets")
            .get()
            .addOnSuccessListener { documents ->

                if (requestNumber != petsRequestNumber ||
                    isFinishing || isDestroyed
                ) {
                    return@addOnSuccessListener
                }

                petIds.clear()
                petNames.clear()

                for (document in documents) {
                    petIds.add(document.id)
                    petNames.add(
                        document.getString("petName") ?: "Unknown Pet"
                    )
                }

                if (petNames.isEmpty()) {
                    historyRequestNumber++
                    petNames.add("No pets available")
                    btnSaveMedicalRecord.isEnabled = false
                    medicalRecordsContainer.removeAllViews()

                    tvNoMedicalRecords.text =
                        "No pets found yet.\nAdd your pet first to start a health journal."

                    tvNoMedicalRecords.visibility = View.VISIBLE
                } else {
                    btnSaveMedicalRecord.isEnabled = true
                    tvNoMedicalRecords.text = "Loading health history..."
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

                if (petIds.isNotEmpty()) {
                    spMedicalPet.setSelection(0)
                    loadMedicalHistory(petIds[0])
                }
            }
            .addOnFailureListener { exception ->

                if (requestNumber != petsRequestNumber ||
                    isFinishing || isDestroyed
                ) {
                    return@addOnFailureListener
                }

                btnSaveMedicalRecord.isEnabled = false

                tvNoMedicalRecords.text =
                    "Could not load your pets. Please check your internet connection."

                tvNoMedicalRecords.visibility = View.VISIBLE

                Toast.makeText(
                    this,
                    "Failed to load pets: ${exception.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun showDatePicker() {
        val calendar = Calendar.getInstance()

        val datePicker = DatePickerDialog(
            this,
            { _, year, month, day ->

                val selectedDate = String.format(
                    Locale.US,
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
        )

        datePicker.datePicker.maxDate = System.currentTimeMillis()
        datePicker.show()
    }

    private fun saveMedicalRecord() {
        val currentUser = auth.currentUser

        if (currentUser == null) {
            Toast.makeText(
                this,
                "Please login first",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val position = spMedicalPet.selectedItemPosition

        if (petIds.isEmpty() || position !in petIds.indices) {
            Toast.makeText(
                this,
                "Please add a pet first",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val vetName = etVetName.text.toString().trim()
        val visitDate = etVisitDate.text.toString().trim()
        val visitReason = etVisitReason.text.toString().trim()
        val diagnosis = etDiagnosis.text.toString().trim()
        val treatment = etTreatment.text.toString().trim()

        if (vetName.isEmpty()) {
            etVetName.error = "Enter doctor name"
            etVetName.requestFocus()
            return
        }

        if (visitDate.isEmpty()) {
            etVisitDate.error = "Select visit date"
            return
        }

        if (visitReason.isEmpty()) {
            etVisitReason.error = "Enter visit reason"
            etVisitReason.requestFocus()
            return
        }

        if (diagnosis.isEmpty()) {
            etDiagnosis.error = "Enter diagnosis"
            etDiagnosis.requestFocus()
            return
        }

        if (treatment.isEmpty()) {
            etTreatment.error = "Enter treatment details"
            etTreatment.requestFocus()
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
        btnSaveMedicalRecord.text = "Saving..."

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

                btnSaveMedicalRecord.isEnabled = true
                btnSaveMedicalRecord.text = "Save Medical Record"

                loadMedicalHistory(selectedPetId)
            }
            .addOnFailureListener { exception ->

                btnSaveMedicalRecord.isEnabled = true
                btnSaveMedicalRecord.text = "Save Medical Record"

                Toast.makeText(
                    this,
                    "Failed to save: ${exception.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun loadMedicalHistory(petId: String) {
        val currentUser = auth.currentUser ?: return

        val requestNumber = ++historyRequestNumber

        medicalRecordsContainer.removeAllViews()

        tvNoMedicalRecords.text = "Loading health history..."
        tvNoMedicalRecords.visibility = View.VISIBLE

        db.collection("users")
            .document(currentUser.uid)
            .collection("pets")
            .document(petId)
            .collection("medicalRecords")
            .get()
            .addOnSuccessListener { documents ->

                if (requestNumber != historyRequestNumber ||
                    isFinishing || isDestroyed
                ) {
                    return@addOnSuccessListener
                }

                medicalRecordsContainer.removeAllViews()

                if (documents.isEmpty) {
                    tvNoMedicalRecords.text =
                        "No medical visits yet.\nYour pet's health history will appear here."

                    tvNoMedicalRecords.visibility = View.VISIBLE
                    return@addOnSuccessListener
                }

                tvNoMedicalRecords.visibility = View.GONE

                val sortedDocuments = documents.documents.sortedByDescending {
                    it.getString("visitDate") ?: ""
                }

                for (document in sortedDocuments) {

                    val vetName =
                        document.getString("vetName") ?: "Not provided"

                    val visitDate =
                        document.getString("visitDate") ?: "Not provided"

                    val visitReason =
                        document.getString("visitReason") ?: "Not provided"

                    val diagnosis =
                        document.getString("diagnosis") ?: "Not provided"

                    val treatment =
                        document.getString("treatment") ?: "Not provided"

                    addMedicalRecordCard(
                        vetName,
                        visitDate,
                        visitReason,
                        diagnosis,
                        treatment
                    )
                }
            }
            .addOnFailureListener { exception ->

                if (requestNumber != historyRequestNumber ||
                    isFinishing || isDestroyed
                ) {
                    return@addOnFailureListener
                }

                medicalRecordsContainer.removeAllViews()

                tvNoMedicalRecords.text =
                    "Unable to load history. Please check your connection."

                tvNoMedicalRecords.visibility = View.VISIBLE

                Toast.makeText(
                    this,
                    "Failed to load history: ${exception.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun addMedicalRecordCard(
        vetName: String,
        visitDate: String,
        visitReason: String,
        diagnosis: String,
        treatment: String
    ) {

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(18))
            background = roundedBackground(beige, borderBrown, 22)
        }

        val cardParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            bottomMargin = dp(16)
        }

        val topRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val iconCircle = TextView(this).apply {
            text = "✚"
            textSize = 23f
            gravity = Gravity.CENTER
            setTextColor(brown)
            background = roundedBackground(softSage, softSage, 50)
        }

        topRow.addView(
            iconCircle,
            LinearLayout.LayoutParams(dp(48), dp(48))
        )

        val titleColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), 0, 0, 0)
        }

        val title = TextView(this).apply {
            text = "Vet Visit"
            textSize = 18f
            setTextColor(brown)
            setTypeface(null, Typeface.BOLD)
        }

        val date = TextView(this).apply {
            text = visitDate
            textSize = 13f
            setTextColor(mutedBrown)
            setPadding(0, dp(4), 0, 0)
        }

        titleColumn.addView(title)
        titleColumn.addView(date)

        topRow.addView(
            titleColumn,
            LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
        )

        val badge = TextView(this).apply {
            text = "SAVED"
            textSize = 10f
            setTextColor(Color.rgb(65, 105, 76))
            setTypeface(null, Typeface.BOLD)
            setPadding(dp(10), dp(6), dp(10), dp(6))
            background = roundedBackground(softSage, softSage, 30)
        }

        topRow.addView(badge)
        card.addView(topRow)

        addCardDivider(card)

        addDetail(card, "Doctor", vetName)
        addDetail(card, "Visit Reason", visitReason, cream)
        addDetail(card, "Diagnosis", diagnosis)
        addDetail(card, "Treatment / Medicines", treatment, cream)

        medicalRecordsContainer.addView(card, cardParams)
    }

    private fun addDetail(
        parent: LinearLayout,
        heading: String,
        value: String,
        accent: Int = Color.TRANSPARENT
    ) {

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))

            if (accent != Color.TRANSPARENT) {
                background = roundedBackground(accent, accent, 14)
            }
        }

        val headingView = TextView(this).apply {
            text = heading
            textSize = 13f
            setTextColor(mutedBrown)
            setTypeface(null, Typeface.BOLD)
        }

        val valueView = TextView(this).apply {
            text = value
            textSize = 15f
            setTextColor(brown)
            setPadding(0, dp(4), 0, 0)
        }

        container.addView(headingView)
        container.addView(valueView)

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            bottomMargin = dp(8)
        }

        parent.addView(container, params)
    }

    private fun addCardDivider(parent: LinearLayout) {
        val divider = View(this).apply {
            setBackgroundColor(borderBrown)
        }

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dp(1)
        ).apply {
            topMargin = dp(14)
            bottomMargin = dp(12)
        }

        parent.addView(divider, params)
    }

    private fun roundedBackground(
        fillColor: Int,
        strokeColor: Int,
        radius: Int
    ): GradientDrawable {

        return GradientDrawable().apply {
            setColor(fillColor)
            cornerRadius = dp(radius).toFloat()
            setStroke(dp(1), strokeColor)
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
}
