
package com.example.petcareaisys

import android.app.DatePickerDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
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
    private lateinit var tvCurrentWeight: TextView
    private lateinit var tvWeightChange: TextView

    private lateinit var recordsContainer: LinearLayout
    private lateinit var growthChart: GrowthChartView
    private lateinit var growthRing: GrowthRingView

    private var dobMillis = 0L
    private var selectedDateMillis = System.currentTimeMillis()

    private val dateFormat =
        SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

    private val brown = Color.rgb(73, 53, 42)
    private val caramel = Color.rgb(181, 139, 99)
    private val cream = Color.rgb(248, 240, 229)
    private val muted = Color.rgb(130, 112, 98)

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
        tvCurrentWeight = findViewById(R.id.tvCurrentWeight)
        tvWeightChange = findViewById(R.id.tvWeightChange)

        recordsContainer = findViewById(R.id.growthRecordsContainer)
        growthChart = findViewById(R.id.growthChart)
        growthRing = findViewById(R.id.growthRing)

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
                    Toast.makeText(this, "Date of birth cannot be in the future", Toast.LENGTH_SHORT).show()
                    return@DatePickerDialog
                }

                dobMillis = selected.timeInMillis
                tvDob.text = "Date of Birth: ${dateFormat.format(Date(dobMillis))}"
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
                    Toast.makeText(this, "Measurement date cannot be in the future", Toast.LENGTH_SHORT).show()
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
            Toast.makeText(this, "Date of birth must be before measurement date", Toast.LENGTH_LONG).show()
            return
        }

        val height = optionalMeasurement(etHeight)
        val length = optionalMeasurement(etLength)
        val chest = optionalMeasurement(etChest)
        val neck = optionalMeasurement(etNeck)

        if (height == null || length == null || chest == null || neck == null) {
            Toast.makeText(this, "Measurements must be positive numbers", Toast.LENGTH_LONG).show()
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
                Toast.makeText(this, "Growth record saved successfully!", Toast.LENGTH_SHORT).show()
                clearForm()
                btnSave.isEnabled = true
                loadGrowthRecords()
            }
            .addOnFailureListener { error ->
                btnSave.isEnabled = true
                Toast.makeText(this, "Save failed: ${error.localizedMessage}", Toast.LENGTH_LONG).show()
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
                    tvSummary.text = "Your pet's growth insights will appear here after saving records."
                    tvCurrentWeight.text = "-- kg"
                    tvWeightChange.text = "Waiting for records"
                    growthRing.setGrowthData(0f, "--", "NO RECORDS")
                    tvChartEmpty.text = "Add at least two weight records to see your progress chart."
                    growthChart.setWeightPoints(emptyList())
                    return@addOnSuccessListener
                }

                tvEmpty.visibility = View.GONE
                val documents = snapshot.documents

                val grouped = documents.groupBy {
                    it.getString("petName")?.trim()?.ifEmpty { "Pet" } ?: "Pet"
                }

                val firstPetRecords = grouped.values.firstOrNull().orEmpty()
                val first = firstPetRecords.firstOrNull()
                val latest = firstPetRecords.lastOrNull()

                if (first != null && latest != null) {
                    val firstWeight = readMeasurement(first, "weightKg")
                    val latestWeight = readMeasurement(latest, "weightKg")
                    val difference = latestWeight - firstWeight

                    // Keep percentage as Double to match formatNumber(Double).
                    val percentage: Double = if (firstWeight > 0.0) {
                        kotlin.math.abs(difference) / firstWeight * 100.0
                    } else {
                        0.0
                    }

                    tvCurrentWeight.text = "${formatNumber(latestWeight)} kg"

                    tvWeightChange.text = when {
                        firstPetRecords.size < 2 -> "Add another record to compare"
                        difference > 0 -> "+${formatNumber(difference)} kg recorded"
                        difference < 0 -> "-${formatNumber(-difference)} kg recorded"
                        else -> "No recorded weight change"
                    }

                    val ringValue = when {
                        firstPetRecords.size < 2 -> "--"
                        difference > 0 -> "+${formatNumber(percentage)}%"
                        difference < 0 -> "-${formatNumber(percentage)}%"
                        else -> "0%"
                    }

                    growthRing.setGrowthData(
                        percentage.toFloat(),
                        ringValue,
                        "WEIGHT CHANGE"
                    )
                }

                val summary = grouped.map { (petName, petRecords) ->
                    val latestRecord = petRecords.last()
                    val weight = readMeasurement(latestRecord, "weightKg")
                    val dob = latestRecord.getLong("dobMillis") ?: 0L
                    val age = if (dob > 0) calculateAge(dob) else "Not provided"

                    "$petName  •  $age\nLatest recorded weight: ${formatNumber(weight)} kg\n${petRecords.size} growth record(s)"
                }

                tvSummary.text = summary.joinToString("\n\n")

                addSectionHeading("Growth Overview")

                grouped.forEach { (petName, petRecords) ->
                    addGrowthStatusCard(petName, petRecords)
                }

                val chartPetName = grouped.keys.firstOrNull()
                val chartRecords = if (chartPetName != null) {
                    grouped[chartPetName].orEmpty().mapNotNull { document ->
                        val weight = readMeasurement(document, "weightKg")
                        val date = document.getLong("dateMillis")
                        if (weight > 0 && date != null) Pair(date, weight) else null
                    }
                } else emptyList()

                growthChart.setWeightPoints(chartRecords)
                tvChartEmpty.text = if (chartRecords.size >= 2) {
                    "Recorded weight history for $chartPetName"
                } else {
                    "Add another weight record for $chartPetName to compare progress."
                }

                addSectionHeading("Measurement History")

                documents.asReversed().forEach { document ->
                    addRecordCard(
                        document.id,
                        uid,
                        document.getString("petName") ?: "Pet",
                        readMeasurement(document, "weightKg"),
                        document.getLong("dateMillis") ?: 0L,
                        document.getLong("dobMillis") ?: 0L,
                        readMeasurement(document, "heightCm"),
                        readMeasurement(document, "bodyLengthCm"),
                        readMeasurement(document, "chestCm"),
                        readMeasurement(document, "neckCm"),
                        document.getString("milestone") ?: "",
                        document.getString("notes") ?: ""
                    )
                }
            }
            .addOnFailureListener { error ->
                Toast.makeText(this, "Could not load records: ${error.localizedMessage}", Toast.LENGTH_LONG).show()
            }
    }

    private fun addGrowthStatusCard(petName: String, petRecords: List<DocumentSnapshot>) {
        val first = petRecords.first()
        val latest = petRecords.last()
        val difference = readMeasurement(latest, "weightKg") - readMeasurement(first, "weightKg")

        val status = when {
            petRecords.size < 2 -> "More records needed"
            difference > 0 -> "Recorded weight increased"
            difference < 0 -> "Recorded weight decreased"
            else -> "Recorded weight is stable"
        }

        val message = when {
            petRecords.size < 2 -> "Add another measurement to compare the trend."
            difference > 0 -> "Recorded change: +${formatNumber(difference)} kg"
            difference < 0 -> "Recorded change: -${formatNumber(-difference)} kg. If this continues, discuss it with your vet."
            else -> "No difference between the first and latest records."
        }

        val accent = when {
            petRecords.size < 2 -> Color.rgb(190, 135, 65)
            difference < 0 -> Color.rgb(177, 92, 78)
            else -> Color.rgb(91, 128, 99)
        }

        val card = makeCard()
        card.orientation = LinearLayout.HORIZONTAL
        card.gravity = Gravity.CENTER_VERTICAL
        card.setPadding(dp(15), dp(15), dp(15), dp(15))

        val indicator = TextView(this)
        indicator.text = "●"
        indicator.textSize = 30f
        indicator.setTextColor(accent)

        val column = LinearLayout(this)
        column.orientation = LinearLayout.VERTICAL
        column.setPadding(dp(12), 0, 0, 0)

        column.addView(makeText(petName, 17f, brown, true))
        column.addView(makeText(status, 14f, accent, true))
        column.addView(makeText(message, 13f, muted, false))

        card.addView(indicator)
        card.addView(column, LinearLayout.LayoutParams(0, -2, 1f))
        addCardToList(card)
    }

    private fun addSectionHeading(heading: String) {
        val title = makeText(heading, 19f, cream, true)
        title.setPadding(0, dp(18), 0, dp(12))
        recordsContainer.addView(title)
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
        val card = makeCard()
        card.orientation = LinearLayout.VERTICAL
        card.setPadding(dp(17), dp(16), dp(17), dp(16))

        card.addView(makeText("🐾  $petName", 18f, brown, true))

        val details = mutableListOf<String>()
        details.add("Weight: ${formatNumber(weight)} kg")
        if (height > 0) details.add("Height: ${formatNumber(height)} cm")
        if (length > 0) details.add("Body length: ${formatNumber(length)} cm")
        if (chest > 0) details.add("Chest: ${formatNumber(chest)} cm")
        if (neck > 0) details.add("Neck: ${formatNumber(neck)} cm")
        if (dob > 0 && date > 0) details.add("Age: ${calculateAge(dob, date)}")

        val detailText = makeText(details.joinToString("\n"), 14f, brown, false)
        detailText.setPadding(0, dp(10), 0, dp(7))
        card.addView(detailText)

        card.addView(makeText("Measurement date: ${if (date > 0) dateFormat.format(Date(date)) else "Not available"}", 12f, muted, false))

        if (milestone.isNotBlank()) {
            card.addView(makeText("🏅  $milestone", 14f, brown, true))
        }
        if (notes.isNotBlank()) {
            card.addView(makeText(notes, 13f, muted, false))
        }

        val edit = makeActionButton("Edit Record", caramel)
        val delete = makeActionButton("Delete Record", Color.rgb(126, 78, 61))

        edit.setOnClickListener {
            showEditDialog(documentId, uid, weight, height, length, chest, neck, milestone, notes)
        }
        delete.setOnClickListener { confirmDelete(documentId, uid) }

        card.addView(edit)
        card.addView(delete)
        addCardToList(card)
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

        fun addField(hint: String, value: String, decimal: Boolean = false): EditText {
            val field = EditText(this)
            field.hint = hint
            field.setText(value)
            field.setSingleLine(true)
            if (decimal) {
                field.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            }
            layout.addView(field)
            return field
        }

        val weightField = addField("Weight (kg)", weight.toString(), true)
        val heightField = addField("Height (cm)", if (height > 0) height.toString() else "", true)
        val lengthField = addField("Body length (cm)", if (length > 0) length.toString() else "", true)
        val chestField = addField("Chest (cm)", if (chest > 0) chest.toString() else "", true)
        val neckField = addField("Neck (cm)", if (neck > 0) neck.toString() else "", true)
        val milestoneField = addField("Milestone", milestone)
        val notesField = addField("Notes", notes)

        val dialog = AlertDialog.Builder(this)
            .setTitle("Edit Growth Record")
            .setView(layout)
            .setPositiveButton("Save", null)
            .setNegativeButton("Cancel", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val newWeight = weightField.text.toString().trim().toDoubleOrNull()
                if (newWeight == null || !newWeight.isFinite() || newWeight <= 0) {
                    weightField.error = "Enter a valid weight"
                    return@setOnClickListener
                }

                fun parseOptional(field: EditText): Double? {
                    val text = field.text.toString().trim()
                    if (text.isEmpty()) return 0.0
                    val number = text.toDoubleOrNull()
                    return if (number != null && number > 0 && number.isFinite()) number else null
                }

                val newHeight = parseOptional(heightField)
                val newLength = parseOptional(lengthField)
                val newChest = parseOptional(chestField)
                val newNeck = parseOptional(neckField)

                if (newHeight == null || newLength == null || newChest == null || newNeck == null) {
                    Toast.makeText(this, "Measurements must be positive numbers", Toast.LENGTH_SHORT).show()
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
                        Toast.makeText(this, "Record updated successfully", Toast.LENGTH_SHORT).show()
                        dialog.dismiss()
                        loadGrowthRecords()
                    }
                    .addOnFailureListener { error ->
                        Toast.makeText(this, "Update failed: ${error.localizedMessage}", Toast.LENGTH_LONG).show()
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
                        Toast.makeText(this, "Record deleted successfully", Toast.LENGTH_SHORT).show()
                        loadGrowthRecords()
                    }
                    .addOnFailureListener { error ->
                        Toast.makeText(this, "Delete failed: ${error.localizedMessage}", Toast.LENGTH_LONG).show()
                    }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun makeCard(): LinearLayout {
        val card = LinearLayout(this)
        val bg = GradientDrawable()
        bg.setColor(cream)
        bg.cornerRadius = dp(19).toFloat()
        bg.setStroke(dp(1), Color.rgb(220, 199, 177))
        card.background = bg

        val params = LinearLayout.LayoutParams(-1, -2)
        params.bottomMargin = dp(12)
        card.layoutParams = params
        return card
    }

    private fun addCardToList(card: View) {
        recordsContainer.addView(card)
    }

    private fun makeText(
        value: String,
        size: Float,
        color: Int,
        bold: Boolean
    ): TextView {
        return TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(null, Typeface.BOLD)
            setPadding(0, dp(3), 0, dp(3))
        }
    }

    private fun makeActionButton(label: String, color: Int): Button {
        return Button(this).apply {
            text = label
            setAllCaps(false)
            setTextColor(Color.WHITE)
            backgroundTintList = android.content.res.ColorStateList.valueOf(color)
            layoutParams = LinearLayout.LayoutParams(-1, dp(46)).apply {
                topMargin = dp(7)
            }
        }
    }

    private fun calculateAge(dob: Long, onDate: Long = System.currentTimeMillis()): String {
        val birth = Calendar.getInstance().apply { timeInMillis = dob }
        val current = Calendar.getInstance().apply { timeInMillis = onDate }

        var years = current.get(Calendar.YEAR) - birth.get(Calendar.YEAR)
        var months = current.get(Calendar.MONTH) - birth.get(Calendar.MONTH)

        if (current.get(Calendar.DAY_OF_MONTH) < birth.get(Calendar.DAY_OF_MONTH)) months--
        if (months < 0) {
            years--
            months += 12
        }
        if (years < 0) return "Invalid date"

        return if (years == 0) "$months months" else "$years years, $months months"
    }

    private fun readMeasurement(document: DocumentSnapshot, field: String): Double {
        return document.getDouble(field)
            ?: document.getLong(field)?.toDouble()
            ?: 0.0
    }

    private fun formatNumber(value: Double): String =
        String.format(Locale.getDefault(), "%.2f", value)

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
