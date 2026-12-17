
package com.example.petcareaisys

import android.app.TimePickerDialog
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

    private var currentPetId: String? = null

    private val careTypes = listOf(
        "Feeding",
        "Water",
        "Walking / Exercise",
        "Grooming",
        "Medicine"
    )

    private val careRowColors = listOf(
        "#F2E5D6",
        "#EDE3D7",
        "#F5EDE3"
    )

    private val darkBrown = Color.parseColor("#3B2618")
    private val cream = Color.parseColor("#FFF5E9")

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

        // Force the Save button to use dark brown.
        btnSaveCare.backgroundTintList =
            ColorStateList.valueOf(darkBrown)
        btnSaveCare.setTextColor(cream)

        setupCareTypeSpinner()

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

    private fun setupCareTypeSpinner() {
        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            careTypes
        )

        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        spCareType.adapter = adapter
    }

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

        db.collection("users")
            .document(user.uid)
            .collection("pets")
            .get()
            .addOnSuccessListener { documents ->

                petIds.clear()
                petNames.clear()

                for (document in documents) {
                    petIds.add(document.id)
                    petNames.add(
                        document.getString("petName") ?: "Unknown Pet"
                    )
                }

                if (petNames.isEmpty()) {
                    currentPetId = null
                    careContainer.removeAllViews()
                    btnSaveCare.isEnabled = false
                    tvNoCare.text = "Please add a pet first."
                    tvNoCare.visibility = View.VISIBLE
                    return@addOnSuccessListener
                }

                btnSaveCare.isEnabled = true

                val adapter = ArrayAdapter(
                    this,
                    android.R.layout.simple_spinner_item,
                    petNames
                )

                adapter.setDropDownViewResource(
                    android.R.layout.simple_spinner_dropdown_item
                )

                spCarePet.adapter = adapter
                spCarePet.setSelection(0)

                loadCareHistory(petIds[0])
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
            Toast.makeText(
                this,
                "Please add a pet first",
                Toast.LENGTH_SHORT
            ).show()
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

        currentPetId = petId
        careContainer.removeAllViews()

        tvNoCare.text = "Loading care schedules..."
        tvNoCare.visibility = View.VISIBLE

        db.collection("users")
            .document(user.uid)
            .collection("pets")
            .document(petId)
            .collection("dailyCare")
            .get()
            .addOnSuccessListener { documents ->

                if (currentPetId != petId) {
                    return@addOnSuccessListener
                }

                careContainer.removeAllViews()

                if (documents.isEmpty) {
                    tvNoCare.text = "No care activities available yet."
                    tvNoCare.visibility = View.VISIBLE
                    return@addOnSuccessListener
                }

                tvNoCare.visibility = View.GONE

                val sortedDocuments = documents.sortedByDescending {
                    it.getTimestamp("createdAt")?.toDate()?.time ?: 0L
                }

                for (document in sortedDocuments) {

                    val careType = document.getString("careType") ?: ""
                    val careTitle = document.getString("careTitle") ?: ""
                    val careTime = document.getString("careTime") ?: ""
                    val careNotes = document.getString("careNotes") ?: ""

                    val isCompleted =
                        document.getBoolean("completed") == true

                    val card = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(dp(20), dp(20), dp(20), dp(20))

                        background = roundedBackground(
                            "#F7EFE5",
                            "#DDC9B3",
                            22,
                            1
                        )

                        val params = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        )

                        params.bottomMargin = dp(17)
                        layoutParams = params
                    }

                    val heading = TextView(this).apply {
                        text = "CARE ROUTINE  /  $careType"
                        textSize = 17f
                        setTextColor(darkBrown)
                        setTypeface(null, Typeface.BOLD)
                        setPadding(0, 0, 0, dp(16))
                    }

                    card.addView(heading)

                    addDetailRow(
                        card,
                        "▣",
                        "Activity",
                        careTitle,
                        careRowColors[0]
                    )

                    addDetailRow(
                        card,
                        "◷",
                        "Time",
                        careTime,
                        careRowColors[1]
                    )

                    if (careNotes.isNotBlank()) {
                        addDetailRow(
                            card,
                            "◇",
                            "Notes",
                            careNotes,
                            careRowColors[2]
                        )
                    }

                    val statusButton = Button(this).apply {

                        text = if (isCompleted) {
                            "✓ Completed"
                        } else {
                            "Mark as Completed"
                        }

                        isAllCaps = false
                        textSize = 14f
                        setTypeface(null, Typeface.BOLD)

                        setTextColor(
                            Color.parseColor(
                                if (isCompleted) "#45644B"
                                else "#FFF5E9"
                            )
                        )

                        isEnabled = !isCompleted

                        background = roundedBackground(
                            if (isCompleted) "#E5EFE5" else "#3B2618",
                            if (isCompleted) "#C8DCC9" else "#3B2618",
                            16,
                            1
                        )

                        val params = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            dp(50)
                        )

                        params.topMargin = dp(17)
                        layoutParams = params
                    }

                    statusButton.setOnClickListener {
                        statusButton.isEnabled = false

                        document.reference.update("completed", true)
                            .addOnSuccessListener {

                                statusButton.text = "✓ Completed"

                                statusButton.setTextColor(
                                    Color.parseColor("#45644B")
                                )

                                statusButton.background = roundedBackground(
                                    "#E5EFE5",
                                    "#C8DCC9",
                                    16,
                                    1
                                )

                                Toast.makeText(
                                    this,
                                    "Activity marked as completed",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            .addOnFailureListener { exception ->

                                statusButton.isEnabled = true

                                Toast.makeText(
                                    this,
                                    "Failed: ${exception.message}",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                    }

                    card.addView(statusButton)
                    careContainer.addView(card)
                }
            }
            .addOnFailureListener { exception ->

                if (currentPetId != petId) {
                    return@addOnFailureListener
                }

                tvNoCare.text = "Could not load care schedules."
                tvNoCare.visibility = View.VISIBLE

                Toast.makeText(
                    this,
                    "Failed to load care history: ${exception.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun addDetailRow(
        parent: LinearLayout,
        icon: String,
        label: String,
        value: String,
        rowColor: String
    ) {

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(15), dp(14), dp(15))

            background = roundedBackground(
                rowColor,
                rowColor,
                16,
                0
            )

            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )

            params.bottomMargin = dp(11)
            layoutParams = params
        }

        val labelView = TextView(this).apply {
            text = "$icon   $label"
            textSize = 14f
            setTextColor(Color.parseColor("#49352A"))
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER_VERTICAL
        }

        val valueView = TextView(this).apply {
            text = value
            textSize = 14f
            setTextColor(Color.parseColor("#604A3A"))
            gravity = Gravity.CENTER_VERTICAL or Gravity.END
        }

        row.addView(
            labelView,
            LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1.1f
            )
        )

        row.addView(
            valueView,
            LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
        )

        parent.addView(row)
    }

    private fun roundedBackground(
        fillColor: String,
        strokeColor: String,
        radiusDp: Int,
        strokeWidthDp: Int
    ): GradientDrawable {

        return GradientDrawable().apply {
            setColor(Color.parseColor(fillColor))
            cornerRadius = dp(radiusDp).toFloat()

            if (strokeWidthDp > 0) {
                setStroke(
                    dp(strokeWidthDp),
                    Color.parseColor(strokeColor)
                )
            }
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
}
