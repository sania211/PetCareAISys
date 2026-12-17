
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

    // Professional beige and brown palette
    private val darkBrown = Color.rgb(59, 38, 24)
    private val brown = Color.rgb(73, 53, 42)
    private val mutedBrown = Color.rgb(128, 107, 89)
    private val cream = Color.rgb(250, 246, 240)
    private val lightCream = Color.rgb(255, 249, 241)
    private val beige = Color.rgb(245, 237, 226)
    private val sand = Color.rgb(238, 226, 210)
    private val borderBrown = Color.rgb(220, 199, 177)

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

        // Force the Save button to use the dark brown theme
        btnSaveVaccination.backgroundTintList =
            ColorStateList.valueOf(darkBrown)
        btnSaveVaccination.setTextColor(Color.rgb(255, 245, 233))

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

    override fun onResume() {
        super.onResume()

        if (screenInitialized) {
            loadPets()
        }
    }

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

        // Dates use yyyy-MM-dd format, so string comparison is valid.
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

                // Restore button appearance
                btnSaveVaccination.backgroundTintList =
                    ColorStateList.valueOf(darkBrown)

                loadVaccinationHistory(petId)
            }
            .addOnFailureListener { exception ->

                btnSaveVaccination.isEnabled = true
                btnSaveVaccination.text = "Save Vaccination Record"

                btnSaveVaccination.backgroundTintList =
                    ColorStateList.valueOf(darkBrown)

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

                // Ignore outdated results if another pet was selected.
                if (
                    currentLoadedPetId != petId ||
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

                val sortedDocuments =
                    documents.documents.sortedByDescending {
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

    // PROFESSIONAL BEIGE VACCINATION CARD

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
                dp(20),
                dp(22),
                dp(20),
                dp(12)
            )

            background = roundedBackground(
                lightCream,
                borderBrown,
                dp(20).toFloat()
            )

            elevation = dp(3).toFloat()
        }

        val cardParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            setMargins(0, 0, 0, dp(18))
        }

        card.layoutParams = cardParams

        val heading = TextView(this).apply {
            text = "Vaccination Record #$number"
            textSize = 19f
            setTextColor(darkBrown)
            typeface = Typeface.DEFAULT_BOLD

            setPadding(
                0,
                0,
                0,
                dp(18)
            )
        }

        card.addView(heading)

        addDetail(
            card,
            "Vaccine Name",
            vaccineName,
            beige
        )

        addDetail(
            card,
            "Vaccination Date",
            vaccinationDate,
            sand
        )

        addDetail(
            card,
            "Next Vaccination",
            nextDate,
            beige
        )

        addDetail(
            card,
            "Vet / Doctor",
            vetName,
            sand
        )

        return card
    }

    // BEIGE DETAIL ROWS

    private fun addDetail(
        parent: LinearLayout,
        label: String,
        value: String,
        backgroundColor: Int
    ) {

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL

            setPadding(
                dp(15),
                dp(17),
                dp(15),
                dp(17)
            )

            minimumHeight = dp(65)

            background = roundedBackground(
                backgroundColor,
                borderBrown,
                dp(14).toFloat()
            )
        }

        val rowParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            setMargins(0, 0, 0, dp(10))
        }

        row.layoutParams = rowParams

        val leftLabel = TextView(this).apply {
            text = label
            textSize = 14f
            setTextColor(mutedBrown)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER_VERTICAL
        }

        val rightValue = TextView(this).apply {
            text = value
            textSize = 14f
            setTextColor(brown)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
        }

        row.addView(
            leftLabel,
            LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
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
            setStroke(dp(1), strokeColor)
        }
    }
}
