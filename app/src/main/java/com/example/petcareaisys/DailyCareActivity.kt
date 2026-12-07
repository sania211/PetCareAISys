
package com.example.petcareaisys

import android.app.TimePickerDialog
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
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

class DailyCareActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private lateinit var spCarePet: Spinner
    private lateinit var spCareType: Spinner
    private lateinit var etCareTitle: EditText
    private lateinit var etCareTime: EditText
    private lateinit var etCareNotes: EditText
    private lateinit var btnSaveCare: Button
    private lateinit var tvNoCare: TextView
    private lateinit var careContainer: LinearLayout

    private val petIds = mutableListOf<String>()
    private val petNames = mutableListOf<String>()

    private val careTypes = listOf(
        "Feeding",
        "Water",
        "Walking / Exercise",
        "Grooming",
        "Medicine"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_daily_care)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        spCarePet = findViewById(R.id.spCarePet)
        spCareType = findViewById(R.id.spCareType)
        etCareTitle = findViewById(R.id.etCareTitle)
        etCareTime = findViewById(R.id.etCareTime)
        etCareNotes = findViewById(R.id.etCareNotes)
        btnSaveCare = findViewById(R.id.btnSaveCare)
        tvNoCare = findViewById(R.id.tvNoCare)
        careContainer = findViewById(R.id.careContainer)

        val careAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            careTypes
        )
        careAdapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )
        spCareType.adapter = careAdapter

        etCareTime.setOnClickListener {
            showTimePicker()
        }

        spCarePet.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {

                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    if (position in petIds.indices) {
                        loadCareHistory(petIds[position])
                    }
                }

                override fun onNothingSelected(parent: AdapterView<*>?) {}
            }

        btnSaveCare.setOnClickListener {
            saveCareSchedule()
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
                    btnSaveCare.isEnabled = false
                    tvNoCare.text = "Please add a pet first."
                    tvNoCare.visibility = View.VISIBLE
                }

                val adapter = ArrayAdapter(
                    this,
                    android.R.layout.simple_spinner_item,
                    petNames
                )

                adapter.setDropDownViewResource(
                    android.R.layout.simple_spinner_dropdown_item
                )

                spCarePet.adapter = adapter
            }
            .addOnFailureListener { exception ->
                Toast.makeText(
                    this,
                    "Failed to load pets: ${exception.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun showTimePicker() {
        val calendar = Calendar.getInstance()

        TimePickerDialog(
            this,
            { _, hour, minute ->

                val selectedTime = String.format(
                    Locale.US,
                    "%02d:%02d",
                    hour,
                    minute
                )

                etCareTime.setText(selectedTime)
            },
            calendar.get(Calendar.HOUR_OF_DAY),
            calendar.get(Calendar.MINUTE),
            false
        ).show()
    }

    private fun saveCareSchedule() {
        val user = auth.currentUser ?: return
        val position = spCarePet.selectedItemPosition

        if (position !in petIds.indices) {
            Toast.makeText(this, "Please add a pet first", Toast.LENGTH_SHORT).show()
            return
        }

        val careType = spCareType.selectedItem.toString()
        val careTitle = etCareTitle.text.toString().trim()
        val careTime = etCareTime.text.toString().trim()
        val careNotes = etCareNotes.text.toString().trim()

        if (careTitle.isEmpty()) {
            etCareTitle.error = "Enter activity details"
            return
        }

        if (careTime.isEmpty()) {
            etCareTime.error = "Select activity time"
            return
        }

        val petId = petIds[position]

        val careData = hashMapOf<String, Any>(
            "careType" to careType,
            "careTitle" to careTitle,
            "careTime" to careTime,
            "careNotes" to careNotes,
            "completed" to false,
            "createdAt" to FieldValue.serverTimestamp()
        )

        btnSaveCare.isEnabled = false

        db.collection("users")
            .document(user.uid)
            .collection("pets")
            .document(petId)
            .collection("dailyCare")
            .add(careData)
            .addOnSuccessListener {

                Toast.makeText(
                    this,
                    "Daily care schedule saved successfully!",
                    Toast.LENGTH_SHORT
                ).show()

                etCareTitle.text.clear()
                etCareTime.text.clear()
                etCareNotes.text.clear()

                loadCareHistory(petId)
                btnSaveCare.isEnabled = true
            }
            .addOnFailureListener { exception ->

                btnSaveCare.isEnabled = true

                Toast.makeText(
                    this,
                    "Failed to save: ${exception.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun loadCareHistory(petId: String) {
        val user = auth.currentUser ?: return

        careContainer.removeAllViews()

        db.collection("users")
            .document(user.uid)
            .collection("pets")
            .document(petId)
            .collection("dailyCare")
            .get()
            .addOnSuccessListener { documents ->

                careContainer.removeAllViews()

                if (documents.isEmpty) {
                    tvNoCare.visibility = View.VISIBLE
                    return@addOnSuccessListener
                }

                tvNoCare.visibility = View.GONE

                for (document in documents) {

                    val careType = document.getString("careType") ?: ""
                    val careTitle = document.getString("careTitle") ?: ""
                    val careTime = document.getString("careTime") ?: ""
                    val careNotes = document.getString("careNotes") ?: ""

                    val card = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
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

                    val details = TextView(this).apply {
                        text = "$careType\n\n" +
                                "Activity: $careTitle\n" +
                                "Time: $careTime\n" +
                                "Notes: $careNotes"

                        textSize = 15f
                        setTextColor(Color.rgb(38, 58, 48))
                    }

                    card.addView(details)

                    val btnComplete = Button(this).apply {
                        text = if (document.getBoolean("completed") == true) {
                            "Completed"
                        } else {
                            "Mark as Completed"
                        }

                        isEnabled = document.getBoolean("completed") != true
                    }

                    btnComplete.setOnClickListener {
                        btnComplete.isEnabled = false

                        document.reference.update("completed", true)
                            .addOnSuccessListener {
                                btnComplete.text = "Completed"
                                Toast.makeText(
                                    this,
                                    "Activity marked as completed",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            .addOnFailureListener { exception ->
                                btnComplete.isEnabled = true
                                Toast.makeText(
                                    this,
                                    "Failed: ${exception.message}",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                    }

                    card.addView(btnComplete)
                    careContainer.addView(card)
                }
            }
            .addOnFailureListener { exception ->
                Toast.makeText(
                    this,
                    "Failed to load care history: ${exception.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }
}
