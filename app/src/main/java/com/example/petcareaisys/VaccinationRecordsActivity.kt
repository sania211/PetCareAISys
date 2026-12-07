
package com.example.petcareaisys

import android.app.DatePickerDialog
import android.os.Bundle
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
                        loadVaccinationHistory(petIds[position])
                    }
                }

                override fun onNothingSelected(parent: AdapterView<*>?) {}
            }

        btnSaveVaccination.setOnClickListener {
            saveVaccination()
        }

        loadPets()
    }

    private fun loadPets() {
        val user = auth.currentUser

        if (user == null) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        db.collection("users")
            .document(user.uid)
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
                    btnSaveVaccination.isEnabled = false
                    tvNoVaccinations.text = "Please add a pet first."
                    tvNoVaccinations.visibility = View.VISIBLE
                }

                val adapter = ArrayAdapter(
                    this,
                    android.R.layout.simple_spinner_item,
                    petNames
                )

                adapter.setDropDownViewResource(
                    android.R.layout.simple_spinner_dropdown_item
                )

                spVaccinationPet.adapter = adapter
            }
            .addOnFailureListener { exception ->
                Toast.makeText(
                    this,
                    "Failed to load pets: ${exception.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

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

    private fun saveVaccination() {
        val user = auth.currentUser ?: return
        val position = spVaccinationPet.selectedItemPosition

        if (position !in petIds.indices) {
            Toast.makeText(this, "Please add a pet first", Toast.LENGTH_SHORT).show()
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

                loadVaccinationHistory(petId)
                btnSaveVaccination.isEnabled = true
            }
            .addOnFailureListener { exception ->

                btnSaveVaccination.isEnabled = true

                Toast.makeText(
                    this,
                    "Failed to save: ${exception.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun loadVaccinationHistory(petId: String) {
        val user = auth.currentUser ?: return

        vaccinationContainer.removeAllViews()

        db.collection("users")
            .document(user.uid)
            .collection("pets")
            .document(petId)
            .collection("vaccinations")
            .get()
            .addOnSuccessListener { documents ->

                vaccinationContainer.removeAllViews()

                if (documents.isEmpty) {
                    tvNoVaccinations.visibility = View.VISIBLE
                    return@addOnSuccessListener
                }

                tvNoVaccinations.visibility = View.GONE

                for (document in documents) {

                    val vaccineName =
                        document.getString("vaccineName") ?: ""

                    val vaccinationDate =
                        document.getString("vaccinationDate") ?: ""

                    val nextDate =
                        document.getString("nextVaccinationDate") ?: ""

                    val vetName =
                        document.getString("vetName") ?: ""

                    val recordCard = TextView(this).apply {

                        text = "Vaccination Record\n\n" +
                                "Vaccine: $vaccineName\n" +
                                "Vaccination Date: $vaccinationDate\n" +
                                "Next Vaccination: $nextDate\n" +
                                "Vet: $vetName"

                        textSize = 15f
                        setTextColor(android.graphics.Color.rgb(38, 58, 48))
                        setPadding(22, 22, 22, 22)

                        background = android.graphics.drawable.GradientDrawable().apply {
                            setColor(android.graphics.Color.WHITE)
                            cornerRadius = 20f
                            setStroke(
                                2,
                                android.graphics.Color.rgb(40, 116, 81)
                            )
                        }

                        val params = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        )

                        params.setMargins(0, 0, 0, 18)
                        layoutParams = params
                    }

                    vaccinationContainer.addView(recordCard)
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
