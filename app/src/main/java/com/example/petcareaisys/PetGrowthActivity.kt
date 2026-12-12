
package com.example.petcareaisys

import android.app.DatePickerDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class PetGrowthActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private lateinit var etPetName: EditText
    private lateinit var etWeight: EditText
    private lateinit var etHeight: EditText
    private lateinit var etLength: EditText
    private lateinit var etChest: EditText
    private lateinit var etNeck: EditText
    private lateinit var etMilestone: EditText
    private lateinit var etNotes: EditText

    private lateinit var btnDob: Button
    private lateinit var btnDate: Button
    private lateinit var btnSave: Button

    private lateinit var tvDob: TextView
    private lateinit var tvSelectedDate: TextView
    private lateinit var tvSummary: TextView
    private lateinit var tvEmpty: TextView
    private lateinit var tvChartEmpty: TextView

    private lateinit var recordsContainer: LinearLayout
    private lateinit var growthChart: GrowthChartView

    private var dobMillis = 0L
    private var selectedDateMillis = System.currentTimeMillis()

    private val dateFormat =
        SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pet_growth)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        etPetName = findViewById(R.id.etGrowthPetName)
        etWeight = findViewById(R.id.etGrowthWeight)
        etHeight = findViewById(R.id.etGrowthHeight)
        etLength = findViewById(R.id.etGrowthLength)
        etChest = findViewById(R.id.etGrowthChest)
        etNeck = findViewById(R.id.etGrowthNeck)
        etMilestone = findViewById(R.id.etGrowthMilestone)
        etNotes = findViewById(R.id.etGrowthNotes)

        btnDob = findViewById(R.id.btnGrowthDob)
        btnDate = findViewById(R.id.btnGrowthDate)
        btnSave = findViewById(R.id.btnSaveGrowth)

        tvDob = findViewById(R.id.tvGrowthDob)
        tvSelectedDate = findViewById(R.id.tvGrowthSelectedDate)
        tvSummary = findViewById(R.id.tvGrowthSummary)
        tvEmpty = findViewById(R.id.tvGrowthEmpty)
        tvChartEmpty = findViewById(R.id.tvGrowthChartEmpty)

        recordsContainer = findViewById(R.id.growthRecordsContainer)
        growthChart = findViewById(R.id.growthChart)

        updateDateText()

        btnDob.setOnClickListener { openDobPicker() }
        btnDate.setOnClickListener { openMeasurementDatePicker() }
        btnSave.setOnClickListener { saveGrowthRecord() }

        loadGrowthRecords()
    }

    private fun openDobPicker() {
        val calendar = Calendar.getInstance()

        DatePickerDialog(
            this,
            { _, year, month, day ->
                val selected = Calendar.getInstance()
                selected.set(year, month, day, 12, 0, 0)
                selected.set(Calendar.MILLISECOND, 0)

                if (selected.timeInMillis > System.currentTimeMillis()) {
                    Toast.makeText(
                        this,
                        "Date of birth cannot be in the future",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@DatePickerDialog
                }

                dobMillis = selected.timeInMillis
                tvDob.text =
                    "Date of Birth: ${dateFormat.format(Date(dobMillis))}"
                btnDob.text = "Change Date of Birth"
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun openMeasurementDatePicker() {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = selectedDateMillis

        DatePickerDialog(
            this,
            { _, year, month, day ->
                val selected = Calendar.getInstance()
                selected.set(year, month, day, 12, 0, 0)
                selected.set(Calendar.MILLISECOND, 0)

                if (selected.timeInMillis > System.currentTimeMillis()) {
                    Toast.makeText(
                        this,
                        "Measurement date cannot be in the future",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@DatePickerDialog
                }

                selectedDateMillis = selected.timeInMillis
                updateDateText()
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun updateDateText() {
        tvSelectedDate.text =
            "Measurement Date: ${dateFormat.format(Date(selectedDateMillis))}"
    }

    private fun saveGrowthRecord() {
        val petName = etPetName.text.toString().trim()
        val weight = etWeight.text.toString().trim().toDoubleOrNull()

        if (petName.isEmpty()) {
            etPetName.error = "Enter pet name"
            etPetName.requestFocus()
            return
        }

        if (weight == null || !weight.isFinite() || weight <= 0) {
            etWeight.error = "Enter a valid weight greater than zero"
            etWeight.requestFocus()
            return
        }

        if (dobMillis > 0 && dobMillis > selectedDateMillis) {
            Toast.makeText(
                this,
                "Date of birth must be before measurement date",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val height = optionalMeasurement(etHeight)
        val length = optionalMeasurement(etLength)
        val chest = optionalMeasurement(etChest)
        val neck = optionalMeasurement(etNeck)

        if (height == null || length == null ||
            chest == null || neck == null
        ) {
            Toast.makeText(
                this,
                "Measurements must be positive numbers",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val uid = auth.currentUser?.uid
        if (uid == null) {
            Toast.makeText(this, "Please login again", Toast.LENGTH_LONG).show()
            return
        }

        btnSave.isEnabled = false

        val record = hashMapOf<String, Any>(
            "petName" to petName,
            "weightKg" to weight,
            "dateMillis" to selectedDateMillis,
            "dobMillis" to dobMillis,
            "heightCm" to height,
            "bodyLengthCm" to length,
            "chestCm" to chest,
            "neckCm" to neck,
            "milestone" to etMilestone.text.toString().trim(),
            "notes" to etNotes.text.toString().trim(),
            "createdAt" to System.currentTimeMillis()
        )

        db.collection("users").document(uid)
            .collection("pet_weight_records")
            .add(record)
            .addOnSuccessListener {
                Toast.makeText(
                    this,
                    "Growth record saved successfully!",
                    Toast.LENGTH_SHORT
                ).show()

                clearForm()
                btnSave.isEnabled = true
                loadGrowthRecords()
            }
            .addOnFailureListener { error ->
                btnSave.isEnabled = true
                Toast.makeText(
                    this,
                    "Save failed: ${error.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun optionalMeasurement(field: EditText): Double? {
        val text = field.text.toString().trim()

        if (text.isEmpty()) return 0.0

        val value = text.toDoubleOrNull() ?: return null
        return if (value > 0 && value.isFinite()) value else null
    }

    private fun clearForm() {
        etPetName.text.clear()
        etWeight.text.clear()
        etHeight.text.clear()
        etLength.text.clear()
        etChest.text.clear()
        etNeck.text.clear()
        etMilestone.text.clear()
        etNotes.text.clear()

        dobMillis = 0L
        tvDob.text = "Date of birth not selected"
        btnDob.text = "Select Date of Birth"

        selectedDateMillis = System.currentTimeMillis()
        updateDateText()
    }

    private fun loadGrowthRecords() {
        val uid = auth.currentUser?.uid ?: return

        db.collection("users").document(uid)
            .collection("pet_weight_records")
            .orderBy("dateMillis", Query.Direction.ASCENDING)
            .get()
            .addOnSuccessListener { snapshot ->

                recordsContainer.removeAllViews()

                if (snapshot.isEmpty) {
                    tvEmpty.visibility = View.VISIBLE
                    tvSummary.text = "No growth data available yet."
                    tvChartEmpty.text =
                        "Add at least two weight records for a pet to see its chart."
                    growthChart.setWeightPoints(emptyList())
                    return@addOnSuccessListener
                }

                tvEmpty.visibility = View.GONE

                val documents = snapshot.documents

                val grouped = documents.groupBy {
                    it.getString("petName")?.trim()?.ifEmpty { "Pet" } ?: "Pet"
                }

                val summaryLines = mutableListOf<String>()

                grouped.forEach { (petName, petRecords) ->

                    val first = petRecords.first()
                    val latest = petRecords.last()

                    val firstWeight = readMeasurement(first, "weightKg")
                    val latestWeight = readMeasurement(latest, "weightKg")
                    val difference = latestWeight - firstWeight

                    val changeText = when {
                        petRecords.size < 2 ->
                            "Add another record for comparison"

                        difference > 0 ->
                            "Recorded weight increased by ${formatNumber(difference)} kg"

                        difference < 0 ->
                            "Recorded weight decreased by ${formatNumber(-difference)} kg"

                        else ->
                            "Recorded weight is stable"
                    }

                    val latestDob = latest.getLong("dobMillis") ?: 0L
                    val ageText =
                        if (latestDob > 0) calculateAge(latestDob)
                        else "Not provided"

                    summaryLines.add(
                        "$petName\n" +
                                "Current age: $ageText\n" +
                                "Latest weight: ${formatNumber(latestWeight)} kg\n" +
                                changeText
                    )
                }

                tvSummary.text = summaryLines.joinToString(
                    "\n\n──────────────\n\n"
                )

                // Overall growth status cards
                addSectionHeading("Growth Overview")

                grouped.forEach { (petName, petRecords) ->
                    addGrowthStatusCard(petName, petRecords)
                }

                // Chart for the first pet in the grouped records
                val chartPetName = grouped.keys.firstOrNull()

                val chartRecords = if (chartPetName != null) {
                    grouped[chartPetName].orEmpty().mapNotNull { document ->
                        val weight = readMeasurement(document, "weightKg")
                        val date = document.getLong("dateMillis")

                        if (weight > 0 && date != null) {
                            Pair(date, weight)
                        } else {
                            null
                        }
                    }
                } else {
                    emptyList()
                }

                growthChart.setWeightPoints(chartRecords)

                tvChartEmpty.text =
                    if (chartRecords.size >= 2) {
                        "Weight progress chart for $chartPetName"
                    } else {
                        "Add another weight record for $chartPetName to see the chart."
                    }

                tvChartEmpty.visibility = View.VISIBLE

                // Measurement history
                addSectionHeading("Measurement History")

                documents.asReversed().forEach { document ->

                    val petName = document.getString("petName") ?: "Pet"
                    val weight = readMeasurement(document, "weightKg")
                    val date = document.getLong("dateMillis") ?: 0L
                    val dob = document.getLong("dobMillis") ?: 0L
                    val height = readMeasurement(document, "heightCm")
                    val length = readMeasurement(document, "bodyLengthCm")
                    val chest = readMeasurement(document, "chestCm")
                    val neck = readMeasurement(document, "neckCm")
                    val milestone = document.getString("milestone") ?: ""
                    val notes = document.getString("notes") ?: ""

                    addRecordCard(
                        document.id,
                        uid,
                        petName,
                        weight,
                        date,
                        dob,
                        height,
                        length,
                        chest,
                        neck,
                        milestone,
                        notes
                    )
                }
            }
            .addOnFailureListener { error ->
                Toast.makeText(
                    this,
                    "Could not load records: ${error.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun addGrowthStatusCard(
        petName: String,
        petRecords: List<DocumentSnapshot>
    ) {
        val first = petRecords.first()
        val latest = petRecords.last()

        val firstWeight = readMeasurement(first, "weightKg")
        val latestWeight = readMeasurement(latest, "weightKg")
        val difference = latestWeight - firstWeight

        val color: Int
        val status: String
        val message: String

        when {
            petRecords.size < 2 -> {
                color = Color.rgb(230, 165, 35)
                status = "Not enough data"
                message = "Add another measurement to compare weight."
            }

            difference > 0 -> {
                color = Color.rgb(46, 150, 85)
                status = "Positive recorded trend"
                message = "Recorded weight increased by ${formatNumber(difference)} kg."
            }

            difference < 0 -> {
                color = Color.rgb(205, 65, 65)
                status = "Weight decreased"
                message = "Recorded weight decreased by ${formatNumber(-difference)} kg. Review the measurements; repeated decreases should be discussed with a vet."
            }

            else -> {
                color = Color.rgb(230, 165, 35)
                status = "Stable recorded weight"
                message = "No weight difference between the first and latest records."
            }
        }

        val card = LinearLayout(this)
        card.orientation = LinearLayout.HORIZONTAL
        card.gravity = android.view.Gravity.CENTER_VERTICAL
        card.setPadding(dp(15), dp(15), dp(15), dp(15))

        val background = GradientDrawable()
        background.setColor(Color.WHITE)
        background.cornerRadius = dp(16).toFloat()
        background.setStroke(dp(1), Color.rgb(225, 232, 225))
        card.background = background

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.bottomMargin = dp(12)

        // Colored circular indicator
        val circle = TextView(this)
        circle.text = "●"
        circle.textSize = 35f
        circle.setTextColor(color)
        circle.gravity = android.view.Gravity.CENTER
        circle.width = dp(55)
        circle.height = dp(55)

        val textContainer = LinearLayout(this)
        textContainer.orientation = LinearLayout.VERTICAL
        textContainer.setPadding(dp(12), 0, 0, 0)

        val name = TextView(this)
        name.text = petName
        name.textSize = 17f
        name.setTextColor(Color.rgb(36, 84, 61))
        name.setTypeface(null, Typeface.BOLD)

        val statusText = TextView(this)
        statusText.text = status
        statusText.textSize = 14f
        statusText.setTextColor(color)
        statusText.setTypeface(null, Typeface.BOLD)
        statusText.setPadding(0, dp(4), 0, dp(3))

        val messageText = TextView(this)
        messageText.text = message
        messageText.textSize = 13f
        messageText.setTextColor(Color.rgb(75, 85, 75))

        textContainer.addView(name)
        textContainer.addView(statusText)
        textContainer.addView(messageText)

        card.addView(circle)
        card.addView(
            textContainer,
            LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
        )

        recordsContainer.addView(card, params)
    }

    private fun addSectionHeading(heading: String) {
        val title = TextView(this)
        title.text = heading
        title.textSize = 19f
        title.setTextColor(Color.rgb(36, 84, 61))
        title.setTypeface(null, Typeface.BOLD)
        title.setPadding(0, dp(12), 0, dp(12))

        recordsContainer.addView(
            title,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
    }

    private fun readMeasurement(
        document: DocumentSnapshot,
        field: String
    ): Double {
        return document.getDouble(field)
            ?: document.getLong(field)?.toDouble()
            ?: 0.0
    }

    private fun addRecordCard(
        documentId: String,
        uid: String,
        petName: String,
        weight: Double,
        date: Long,
        dob: Long,
        height: Double,
        length: Double,
        chest: Double,
        neck: Double,
        milestone: String,
        notes: String
    ) {
        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.setPadding(dp(16), dp(15), dp(16), dp(15))

        val background = GradientDrawable()
        background.setColor(Color.WHITE)
        background.cornerRadius = dp(16).toFloat()
        background.setStroke(dp(1), Color.rgb(222, 232, 222))
        card.background = background

        val cardParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        cardParams.bottomMargin = dp(13)

        val title = TextView(this)
        title.text = "🐾 $petName"
        title.textSize = 19f
        title.setTextColor(Color.rgb(36, 84, 61))
        title.setTypeface(null, Typeface.BOLD)
        card.addView(title)

        val details = mutableListOf<String>()
        details.add("Weight: ${formatNumber(weight)} kg")

        if (height > 0) details.add("Height: ${formatNumber(height)} cm")
        if (length > 0) details.add("Body length: ${formatNumber(length)} cm")
        if (chest > 0) details.add("Chest: ${formatNumber(chest)} cm")
        if (neck > 0) details.add("Neck: ${formatNumber(neck)} cm")

        if (dob > 0 && date > 0) {
            details.add("Age on record date: ${calculateAge(dob, date)}")
        }

        val detailText = TextView(this)
        detailText.text = details.joinToString("\n")
        detailText.textSize = 14f
        detailText.setTextColor(Color.rgb(55, 70, 58))
        detailText.setPadding(0, dp(9), 0, dp(5))
        card.addView(detailText)

        val dateText = TextView(this)
        dateText.text = "Measurement date: ${dateFormat.format(Date(date))}"
        dateText.textSize = 13f
        dateText.setTextColor(Color.GRAY)
        card.addView(dateText)

        if (milestone.isNotBlank()) {
            val milestoneText = TextView(this)
            milestoneText.text = "🏅 Milestone: $milestone"
            milestoneText.textSize = 14f
            milestoneText.setTextColor(Color.rgb(36, 84, 61))
            milestoneText.setPadding(0, dp(8), 0, 0)
            card.addView(milestoneText)
        }

        if (notes.isNotBlank()) {
            val noteText = TextView(this)
            noteText.text = "Notes: $notes"
            noteText.textSize = 14f
            noteText.setTextColor(Color.rgb(90, 100, 90))
            noteText.setPadding(0, dp(6), 0, 0)
            card.addView(noteText)
        }

        val editButton = Button(this)
        editButton.text = "Edit Record"
        editButton.setAllCaps(false)
        editButton.setTextColor(Color.WHITE)
        editButton.backgroundTintList =
            android.content.res.ColorStateList.valueOf(Color.rgb(82, 125, 93))

        val deleteButton = Button(this)
        deleteButton.text = "Delete Record"
        deleteButton.setAllCaps(false)
        deleteButton.setTextColor(Color.WHITE)
        deleteButton.backgroundTintList =
            android.content.res.ColorStateList.valueOf(Color.rgb(36, 84, 61))

        val editParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dp(46)
        )
        editParams.topMargin = dp(8)

        val deleteParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dp(46)
        )
        deleteParams.topMargin = dp(8)

        editButton.layoutParams = editParams
        deleteButton.layoutParams = deleteParams

        editButton.setOnClickListener {
            showEditDialog(
                documentId, uid, weight, height, length,
                chest, neck, milestone, notes
            )
        }

        deleteButton.setOnClickListener {
            confirmDelete(documentId, uid)
        }

        card.addView(editButton)
        card.addView(deleteButton)

        recordsContainer.addView(card, cardParams)
    }

    private fun showEditDialog(
        documentId: String,
        uid: String,
        weight: Double,
        height: Double,
        length: Double,
        chest: Double,
        neck: Double,
        milestone: String,
        notes: String
    ) {
        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(dp(20), dp(8), dp(20), dp(4))

        fun addField(
            hint: String,
            value: String,
            decimal: Boolean = false
        ): EditText {
            val field = EditText(this)
            field.hint = hint
            field.setText(value)
            field.setSingleLine(true)

            if (decimal) {
                field.inputType =
                    InputType.TYPE_CLASS_NUMBER or
                            InputType.TYPE_NUMBER_FLAG_DECIMAL
            }

            layout.addView(field)
            return field
        }

        val weightField = addField("Weight (kg)", weight.toString(), true)
        val heightField = addField(
            "Height (cm)",
            if (height > 0) height.toString() else "",
            true
        )
        val lengthField = addField(
            "Body length (cm)",
            if (length > 0) length.toString() else "",
            true
        )
        val chestField = addField(
            "Chest (cm)",
            if (chest > 0) chest.toString() else "",
            true
        )
        val neckField = addField(
            "Neck (cm)",
            if (neck > 0) neck.toString() else "",
            true
        )
        val milestoneField = addField("Milestone", milestone)
        val notesField = addField("Notes", notes)

        val dialog = AlertDialog.Builder(this)
            .setTitle("Edit Growth Record")
            .setView(layout)
            .setPositiveButton("Save", null)
            .setNegativeButton("Cancel", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener {

                    val newWeight =
                        weightField.text.toString().trim().toDoubleOrNull()

                    if (newWeight == null ||
                        !newWeight.isFinite() ||
                        newWeight <= 0
                    ) {
                        weightField.error = "Enter a valid weight"
                        return@setOnClickListener
                    }

                    fun parseOptional(field: EditText): Double? {
                        val text = field.text.toString().trim()
                        if (text.isEmpty()) return 0.0

                        val number = text.toDoubleOrNull()
                        return if (
                            number != null &&
                            number > 0 &&
                            number.isFinite()
                        ) number else null
                    }

                    val newHeight = parseOptional(heightField)
                    val newLength = parseOptional(lengthField)
                    val newChest = parseOptional(chestField)
                    val newNeck = parseOptional(neckField)

                    if (newHeight == null || newLength == null ||
                        newChest == null || newNeck == null
                    ) {
                        Toast.makeText(
                            this,
                            "Measurements must be positive numbers",
                            Toast.LENGTH_SHORT
                        ).show()
                        return@setOnClickListener
                    }

                    val updates = mapOf<String, Any>(
                        "weightKg" to newWeight,
                        "heightCm" to newHeight,
                        "bodyLengthCm" to newLength,
                        "chestCm" to newChest,
                        "neckCm" to newNeck,
                        "milestone" to milestoneField.text.toString().trim(),
                        "notes" to notesField.text.toString().trim()
                    )

                    db.collection("users").document(uid)
                        .collection("pet_weight_records")
                        .document(documentId)
                        .update(updates)
                        .addOnSuccessListener {
                            Toast.makeText(
                                this,
                                "Record updated successfully",
                                Toast.LENGTH_SHORT
                            ).show()

                            dialog.dismiss()
                            loadGrowthRecords()
                        }
                        .addOnFailureListener { error ->
                            Toast.makeText(
                                this,
                                "Update failed: ${error.localizedMessage}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                }
        }

        dialog.show()
    }

    private fun confirmDelete(documentId: String, uid: String) {
        AlertDialog.Builder(this)
            .setTitle("Delete Growth Record")
            .setMessage("Are you sure you want to delete this record?")
            .setPositiveButton("Delete") { _, _ ->

                db.collection("users").document(uid)
                    .collection("pet_weight_records")
                    .document(documentId)
                    .delete()
                    .addOnSuccessListener {
                        Toast.makeText(
                            this,
                            "Record deleted successfully",
                            Toast.LENGTH_SHORT
                        ).show()

                        loadGrowthRecords()
                    }
                    .addOnFailureListener { error ->
                        Toast.makeText(
                            this,
                            "Delete failed: ${error.localizedMessage}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun calculateAge(
        dob: Long,
        onDate: Long = System.currentTimeMillis()
    ): String {
        val birth = Calendar.getInstance()
        birth.timeInMillis = dob

        val current = Calendar.getInstance()
        current.timeInMillis = onDate

        var years =
            current.get(Calendar.YEAR) - birth.get(Calendar.YEAR)

        var months =
            current.get(Calendar.MONTH) - birth.get(Calendar.MONTH)

        if (current.get(Calendar.DAY_OF_MONTH) <
            birth.get(Calendar.DAY_OF_MONTH)
        ) {
            months--
        }

        if (months < 0) {
            years--
            months += 12
        }

        if (years < 0) return "Invalid date"

        return if (years == 0) {
            "$months months"
        } else {
            "$years years, $months months"
        }
    }

    private fun formatNumber(value: Double): String {
        return String.format(Locale.getDefault(), "%.2f", value)
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
}
