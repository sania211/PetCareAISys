
package com.example.petcareaisys

import android.app.DatePickerDialog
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

class VaccinationRecordsActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private lateinit var spVaccinationPet: Spinner
    private lateinit var etVaccineName: EditText
    private lateinit var etVaccinationDate: EditText
    private lateinit var etNextVaccinationDate: EditText
    private lateinit var etVetName: EditText
    private lateinit var btnSaveVaccination: Button
    private lateinit var tvNoVaccinations: TextView
    private lateinit var vaccinationContainer: LinearLayout

    private val petIds = mutableListOf<String>()
    private val petNames = mutableListOf<String>()

    private var currentLoadedPetId: String? = null
    private var screenInitialized = false

    private val brown = Color.rgb(73, 53, 42)
    private val cream = Color.rgb(248, 240, 229)
    private val caramel = Color.rgb(224, 203, 181)
    private val mutedBrown = Color.rgb(139, 118, 98)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_vaccination_records)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        spVaccinationPet = findViewById(R.id.spVaccinationPet)
        etVaccineName = findViewById(R.id.etVaccineName)
        etVaccinationDate = findViewById(R.id.etVaccinationDate)
        etNextVaccinationDate = findViewById(R.id.etNextVaccinationDate)
        etVetName = findViewById(R.id.etVaccinationVetName)
        btnSaveVaccination = findViewById(R.id.btnSaveVaccination)
        tvNoVaccinations = findViewById(R.id.tvNoVaccinations)
        vaccinationContainer = findViewById(R.id.vaccinationContainer)

        etVaccinationDate.setOnClickListener {
            showDatePicker(etVaccinationDate)
        }

        etNextVaccinationDate.setOnClickListener {
            showDatePicker(etNextVaccinationDate)
        }

        spVaccinationPet.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {

                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    if (position in petIds.indices) {
                        val selectedPetId = petIds[position]

                        if (currentLoadedPetId != selectedPetId) {
                            loadVaccinationHistory(selectedPetId)
                        }
                    }
                }

                override fun onNothingSelected(parent: AdapterView<*>?) {}
            }

        btnSaveVaccination.setOnClickListener {
            saveVaccination()
        }

        screenInitialized = true
    }

    // RELOAD DATA WHEN SCREEN OPENS OR RETURNS

    override fun onResume() {
        super.onResume()

        if (screenInitialized) {
            loadPets()
        }
    }

    // DP CONVERSION

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    // LOAD PETS FROM FIRESTORE

    private fun loadPets() {

        val user = auth.currentUser

        if (user == null) {
            Toast.makeText(
                this,
                "Please login first",
                Toast.LENGTH_SHORT
            ).show()
            finish()
            return
        }

        btnSaveVaccination.isEnabled = false

        tvNoVaccinations.text = "Loading your pets..."
        tvNoVaccinations.visibility = View.VISIBLE

        db.collection("users")
            .document(user.uid)
            .collection("pets")
            .get()
            .addOnSuccessListener { documents ->

                if (auth.currentUser?.uid != user.uid || isFinishing) {
                    return@addOnSuccessListener
                }

                petIds.clear()
                petNames.clear()
                currentLoadedPetId = null

                for (document in documents) {
                    petIds.add(document.id)
                    petNames.add(
                        document.getString("petName") ?: "Unknown Pet"
                    )
                }

                val displayNames = if (petNames.isEmpty()) {
                    listOf("No pets available")
                } else {
                    petNames
                }

                val adapter = ArrayAdapter(
                    this,
                    android.R.layout.simple_spinner_item,
                    displayNames
                )

                adapter.setDropDownViewResource(
                    android.R.layout.simple_spinner_dropdown_item
                )

                spVaccinationPet.adapter = adapter

                if (petIds.isEmpty()) {

                    btnSaveVaccination.isEnabled = false
                    vaccinationContainer.removeAllViews()

                    tvNoVaccinations.text = "Please add a pet first."
                    tvNoVaccinations.visibility = View.VISIBLE

                } else {

                    btnSaveVaccination.isEnabled = true

                    // Explicitly load first pet's history
                    loadVaccinationHistory(petIds[0])
                }
            }
            .addOnFailureListener { exception ->

                btnSaveVaccination.isEnabled = false

                tvNoVaccinations.text =
                    "Unable to load pets. Please try again."

                tvNoVaccinations.visibility = View.VISIBLE

                Toast.makeText(
                    this,
                    "Failed to load pets: ${exception.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    // DATE PICKER

    private fun showDatePicker(target: EditText) {

        val calendar = Calendar.getInstance()

        DatePickerDialog(
            this,
            { _, year, month, day ->

                val date = String.format(
                    Locale.US,
                    "%04d-%02d-%02d",
                    year,
                    month + 1,
                    day
                )

                target.setText(date)
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    // SAVE VACCINATION RECORD

    private fun saveVaccination() {

        val user = auth.currentUser ?: return

        val position = spVaccinationPet.selectedItemPosition

        if (position !in petIds.indices) {
            Toast.makeText(
                this,
                "Please add a pet first",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val vaccineName = etVaccineName.text.toString().trim()
        val vaccinationDate = etVaccinationDate.text.toString().trim()
        val nextDate = etNextVaccinationDate.text.toString().trim()
        val vetName = etVetName.text.toString().trim()

        if (vaccineName.isEmpty()) {
            etVaccineName.error = "Enter vaccine name"
            return
        }

        if (vaccinationDate.isEmpty()) {
            etVaccinationDate.error = "Select vaccination date"
            return
        }

        if (nextDate.isEmpty()) {
            etNextVaccinationDate.error = "Select next vaccination date"
            return
        }

        if (vetName.isEmpty()) {
            etVetName.error = "Enter vet name"
            return
        }

        if (nextDate < vaccinationDate) {
            etNextVaccinationDate.error =
                "Next date cannot be before vaccination date"
            return
        }

        val petId = petIds[position]

        val vaccinationData = hashMapOf<String, Any>(
            "vaccineName" to vaccineName,
            "vaccinationDate" to vaccinationDate,
            "nextVaccinationDate" to nextDate,
            "vetName" to vetName,
            "createdAt" to FieldValue.serverTimestamp()
        )

        btnSaveVaccination.isEnabled = false
        btnSaveVaccination.text = "Saving..."

        db.collection("users")
            .document(user.uid)
            .collection("pets")
            .document(petId)
            .collection("vaccinations")
            .add(vaccinationData)
            .addOnSuccessListener {

                Toast.makeText(
                    this,
                    "Vaccination record saved successfully!",
                    Toast.LENGTH_SHORT
                ).show()

                etVaccineName.text.clear()
                etVaccinationDate.text.clear()
                etNextVaccinationDate.text.clear()
                etVetName.text.clear()

                btnSaveVaccination.isEnabled = true
                btnSaveVaccination.text = "Save Vaccination Record"

                // Fetch all records again after saving
                loadVaccinationHistory(petId)
            }
            .addOnFailureListener { exception ->

                btnSaveVaccination.isEnabled = true
                btnSaveVaccination.text = "Save Vaccination Record"

                Toast.makeText(
                    this,
                    "Failed to save: ${exception.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    // LOAD SAVED VACCINATION RECORDS

    private fun loadVaccinationHistory(petId: String) {

        val user = auth.currentUser ?: return

        currentLoadedPetId = petId

        vaccinationContainer.removeAllViews()

        tvNoVaccinations.text = "Loading vaccination history..."
        tvNoVaccinations.visibility = View.VISIBLE

        db.collection("users")
            .document(user.uid)
            .collection("pets")
            .document(petId)
            .collection("vaccinations")
            .get()
            .addOnSuccessListener { documents ->

                // Ignore outdated results if user selected another pet
                if (currentLoadedPetId != petId ||
                    auth.currentUser?.uid != user.uid ||
                    isFinishing
                ) {
                    return@addOnSuccessListener
                }

                vaccinationContainer.removeAllViews()

                if (documents.isEmpty) {

                    tvNoVaccinations.text =
                        "No vaccination records yet.\nYour saved records will appear here."

                    tvNoVaccinations.visibility = View.VISIBLE
                    return@addOnSuccessListener
                }

                tvNoVaccinations.visibility = View.GONE

                val sortedDocuments = documents.documents.sortedByDescending {
                    it.getString("vaccinationDate") ?: ""
                }

                for ((index, document) in sortedDocuments.withIndex()) {

                    val vaccineName =
                        document.getString("vaccineName") ?: "Not available"

                    val vaccinationDate =
                        document.getString("vaccinationDate") ?: "Not available"

                    val nextDate =
                        document.getString("nextVaccinationDate") ?: "Not available"

                    val vetName =
                        document.getString("vetName") ?: "Not available"

                    vaccinationContainer.addView(
                        createVaccinationCard(
                            index + 1,
                            vaccineName,
                            vaccinationDate,
                            nextDate,
                            vetName
                        )
                    )
                }
            }
            .addOnFailureListener { exception ->

                if (currentLoadedPetId != petId) {
                    return@addOnFailureListener
                }

                tvNoVaccinations.text =
                    "Could not load vaccination history. Please try again."

                tvNoVaccinations.visibility = View.VISIBLE

                Toast.makeText(
                    this,
                    "Failed to load history: ${exception.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    // SPACIOUS PASTEL VACCINATION CARD DESIGN

    private fun createVaccinationCard(
        number: Int,
        vaccineName: String,
        vaccinationDate: String,
        nextDate: String,
        vetName: String
    ): LinearLayout {

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL

            setPadding(
                dp(26),
                dp(28),
                dp(26),
                dp(28)
            )

            background = roundedBackground(
                cream,
                caramel,
                dp(28).toFloat()
            )

            elevation = dp(5).toFloat()
        }

        val cardParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            setMargins(0, 0, 0, dp(28))
        }

        card.layoutParams = cardParams

        val heading = TextView(this).apply {
            text = "💉  Vaccination Record #$number"
            textSize = 21f
            setTextColor(brown)
            typeface = Typeface.DEFAULT_BOLD

            setPadding(
                0,
                0,
                0,
                dp(26)
            )
        }

        card.addView(heading)

        addDetail(
            card,
            "🐾",
            "Vaccine Name",
            vaccineName,
            Color.rgb(238, 234, 246)
        )

        addDetail(
            card,
            "📅",
            "Vaccination Date",
            vaccinationDate,
            Color.rgb(248, 232, 232)
        )

        addDetail(
            card,
            "🔔",
            "Next Vaccination",
            nextDate,
            Color.rgb(232, 239, 229)
        )

        addDetail(
            card,
            "🩺",
            "Vet / Doctor",
            vetName,
            Color.rgb(245, 235, 217)
        )

        return card
    }

    // SPACIOUS HORIZONTAL DETAIL BLOCKS

    private fun addDetail(
        parent: LinearLayout,
        emoji: String,
        label: String,
        value: String,
        pastelColor: Int
    ) {

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL

            setPadding(
                dp(22),
                dp(25),
                dp(22),
                dp(25)
            )

            minimumHeight = dp(84)

            background = roundedBackground(
                pastelColor,
                Color.rgb(255, 255, 255),
                dp(22).toFloat()
            )
        }

        val rowParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            setMargins(0, 0, 0, dp(19))
        }

        row.layoutParams = rowParams

        val leftLabel = TextView(this).apply {
            text = "$emoji  $label"
            textSize = 16f
            setTextColor(brown)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER_VERTICAL
        }

        val rightValue = TextView(this).apply {
            text = value
            textSize = 17f
            setTextColor(brown)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            maxWidth = dp(145)
        }

        row.addView(
            leftLabel,
            LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1.2f
            )
        )

        row.addView(
            rightValue,
            LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
        )

        parent.addView(row)
    }

    // ROUNDED BACKGROUND HELPER

    private fun roundedBackground(
        fillColor: Int,
        strokeColor: Int,
        radius: Float
    ): GradientDrawable {

        return GradientDrawable().apply {
            setColor(fillColor)
            cornerRadius = radius
            setStroke(dp(2), strokeColor)
        }
    }
}
