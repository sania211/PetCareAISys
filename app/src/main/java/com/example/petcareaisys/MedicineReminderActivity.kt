
package com.example.petcareaisys

import android.Manifest
import android.app.AlarmManager
import android.app.DatePickerDialog
import android.app.PendingIntent
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class MedicineReminderActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private lateinit var etPetName: EditText
    private lateinit var etMedicineName: EditText
    private lateinit var etDosage: EditText
    private lateinit var etFrequency: EditText
    private lateinit var etMedicineDate: EditText
    private lateinit var etMedicineTime: EditText
    private lateinit var medicineListContainer: LinearLayout
    private lateinit var tvMedicineEmpty: TextView
    private lateinit var tvTotalMedicines: TextView
    private lateinit var tvTodayMedicines: TextView
    private lateinit var saveButton: Button

    // Professional beige and brown card colors
    private val pastelColors = intArrayOf(
        Color.rgb(233, 221, 202), // Warm Beige
        Color.rgb(216, 197, 168), // Sand Beige
        Color.rgb(239, 231, 218), // Soft Cream
        Color.rgb(227, 214, 195), // Taupe Beige
        Color.rgb(233, 221, 202)  // Warm Beige
    )

    private val darkBrown = Color.rgb(73, 53, 42)
    private val mutedBrown = Color.rgb(128, 103, 71)
    private val labelBrown = Color.rgb(105, 84, 65)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_medicine_reminder)

        etPetName = findViewById(R.id.etPetName)
        etMedicineName = findViewById(R.id.etMedicineName)
        etDosage = findViewById(R.id.etDosage)
        etFrequency = findViewById(R.id.etFrequency)
        etMedicineDate = findViewById(R.id.etMedicineDate)
        etMedicineTime = findViewById(R.id.etMedicineTime)

        medicineListContainer = findViewById(R.id.medicineListContainer)
        tvMedicineEmpty = findViewById(R.id.tvMedicineEmpty)
        tvTotalMedicines = findViewById(R.id.tvTotalMedicines)
        tvTodayMedicines = findViewById(R.id.tvTodayMedicines)
        saveButton = findViewById(R.id.btnSaveMedicine)

        etMedicineDate.setOnClickListener { showDatePicker() }
        etMedicineTime.setOnClickListener { showTimePicker() }

        saveButton.setOnClickListener { saveMedicine() }

        requestNotificationPermission()
        loadMedicines()
    }

    private fun userCollection() =
        db.collection("users")
            .document(auth.currentUser?.uid ?: "")
            .collection("medicine_reminders")

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    private fun roundedBackground(
        color: Int,
        radius: Int = 18,
        strokeColor: Int? = null
    ): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()

            if (strokeColor != null) {
                setStroke(dp(1), strokeColor)
            }
        }
    }

    private fun requestNotificationPermission() {
        if (
            Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(
                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                200
            )
        }
    }

    private fun showDatePicker() {
        val calendar = Calendar.getInstance()

        DatePickerDialog(
            this,
            { _, year, month, day ->
                etMedicineDate.setText(
                    String.format(
                        Locale.getDefault(),
                        "%04d-%02d-%02d",
                        year,
                        month + 1,
                        day
                    )
                )
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun showTimePicker() {
        val calendar = Calendar.getInstance()

        TimePickerDialog(
            this,
            { _, hour, minute ->
                val displayCalendar = Calendar.getInstance()
                displayCalendar.set(Calendar.HOUR_OF_DAY, hour)
                displayCalendar.set(Calendar.MINUTE, minute)

                val formatted = SimpleDateFormat(
                    "hh:mm a",
                    Locale.getDefault()
                ).format(displayCalendar.time)

                etMedicineTime.setText(formatted)
            },
            calendar.get(Calendar.HOUR_OF_DAY),
            calendar.get(Calendar.MINUTE),
            false
        ).show()
    }

    private fun parseReminderTime(date: String, time: String): Long? {
        return try {
            val formatter = SimpleDateFormat(
                "yyyy-MM-dd hh:mm a",
                Locale.getDefault()
            )
            formatter.isLenient = false
            formatter.parse("$date $time")?.time
        } catch (e: Exception) {
            null
        }
    }

    private fun scheduleReminder(
        id: String,
        pet: String,
        medicine: String,
        dosage: String,
        date: String,
        time: String
    ) {
        try {
            val triggerTime = parseReminderTime(date, time)

            if (triggerTime == null ||
                triggerTime <= System.currentTimeMillis()
            ) {
                Toast.makeText(
                    this,
                    "Please choose a future date and time.",
                    Toast.LENGTH_LONG
                ).show()
                return
            }

            val alarmManager =
                getSystemService(ALARM_SERVICE) as AlarmManager

            val reminderIntent = Intent(
                this,
                MedicineReminderReceiver::class.java
            ).apply {
                putExtra("reminderId", id)
                putExtra("petName", pet)
                putExtra("medicineName", medicine)
                putExtra("dosage", dosage)
            }

            val pendingIntent = PendingIntent.getBroadcast(
                this,
                id.hashCode(),
                reminderIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or
                        PendingIntent.FLAG_IMMUTABLE
            )

            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerTime,
                pendingIntent
            )

        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Reminder scheduling failed: ${e.message}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun cancelReminder(id: String) {
        val alarmManager =
            getSystemService(ALARM_SERVICE) as AlarmManager

        val reminderIntent = Intent(
            this,
            MedicineReminderReceiver::class.java
        )

        val pendingIntent = PendingIntent.getBroadcast(
            this,
            id.hashCode(),
            reminderIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
        )

        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun saveMedicine() {
        if (auth.currentUser == null) {
            Toast.makeText(
                this,
                "Please login first",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val pet = etPetName.text.toString().trim()
        val medicine = etMedicineName.text.toString().trim()
        val dosage = etDosage.text.toString().trim()
        val frequency = etFrequency.text.toString().trim()
        val date = etMedicineDate.text.toString().trim()
        val time = etMedicineTime.text.toString().trim()

        if (
            pet.isEmpty() || medicine.isEmpty() ||
            dosage.isEmpty() || frequency.isEmpty() ||
            date.isEmpty() || time.isEmpty()
        ) {
            Toast.makeText(
                this,
                "Please fill all fields",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val triggerTime = parseReminderTime(date, time)

        if (triggerTime == null ||
            triggerTime <= System.currentTimeMillis()
        ) {
            Toast.makeText(
                this,
                "Choose a valid future date and time.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val data = hashMapOf(
            "petName" to pet,
            "medicineName" to medicine,
            "dosage" to dosage,
            "frequency" to frequency,
            "date" to date,
            "time" to time,
            "createdAt" to System.currentTimeMillis()
        )

        saveButton.isEnabled = false
        saveButton.text = "Saving..."

        userCollection().add(data)
            .addOnSuccessListener { document ->

                scheduleReminder(
                    document.id,
                    pet,
                    medicine,
                    dosage,
                    date,
                    time
                )

                Toast.makeText(
                    this,
                    "Medicine reminder saved! 💜",
                    Toast.LENGTH_SHORT
                ).show()

                clearFields()
                saveButton.isEnabled = true
                saveButton.text = "Save My Reminder  ♡"
            }
            .addOnFailureListener { error ->
                Toast.makeText(
                    this,
                    "Error: ${error.message}",
                    Toast.LENGTH_LONG
                ).show()

                saveButton.isEnabled = true
                saveButton.text = "Save My Reminder  ♡"
            }
    }

    private fun clearFields() {
        etPetName.text.clear()
        etMedicineName.text.clear()
        etDosage.text.clear()
        etFrequency.text.clear()
        etMedicineDate.text.clear()
        etMedicineTime.text.clear()
    }

    private fun loadMedicines() {
        if (auth.currentUser == null) return

        userCollection().addSnapshotListener(this) { snapshot, error ->

            if (error != null) {
                Toast.makeText(
                    this,
                    "Could not load medicines: ${error.message}",
                    Toast.LENGTH_SHORT
                ).show()
                return@addSnapshotListener
            }

            medicineListContainer.removeAllViews()

            val documents = snapshot?.documents ?: emptyList()

            tvTotalMedicines.text = documents.size.toString()

            val today = SimpleDateFormat(
                "yyyy-MM-dd",
                Locale.getDefault()
            ).format(Calendar.getInstance().time)

            val todayCount = documents.count {
                it.getString("date") == today
            }

            tvTodayMedicines.text = todayCount.toString()

            if (documents.isEmpty()) {
                tvMedicineEmpty.visibility = View.VISIBLE
                return@addSnapshotListener
            }

            tvMedicineEmpty.visibility = View.GONE

            val sortedDocuments = documents.sortedBy {
                it.getString("date") ?: ""
            }

            sortedDocuments.forEachIndexed { index, document ->

                val pet = document.getString("petName") ?: ""
                val name = document.getString("medicineName") ?: ""
                val dosage = document.getString("dosage") ?: ""
                val frequency = document.getString("frequency") ?: ""
                val date = document.getString("date") ?: ""
                val time = document.getString("time") ?: ""

                val card = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(
                        dp(17), dp(17), dp(17), dp(15)
                    )
                    background = roundedBackground(
                        pastelColors[index % pastelColors.size],
                        22
                    )
                    elevation = dp(2).toFloat()
                }

                val header = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                }

                val icon = TextView(this).apply {
                    text = "💊"
                    textSize = 25f
                    gravity = Gravity.CENTER
                    setPadding(dp(10), dp(8), dp(10), dp(8))
                    background = roundedBackground(
                        Color.WHITE,
                        15
                    )
                }

                val titleArea = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(12), 0, 0, 0)
                }

                val medicineTitle = TextView(this).apply {
                    text = name
                    textSize = 17f
                    setTextColor(darkBrown)
                    setTypeface(null, Typeface.BOLD)
                }

                val petTitle = TextView(this).apply {
                    text = "For $pet"
                    textSize = 12f
                    setTextColor(mutedBrown)
                    setPadding(0, dp(3), 0, 0)
                }

                titleArea.addView(medicineTitle)
                titleArea.addView(petTitle)

                header.addView(icon)
                header.addView(
                    titleArea,
                    LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1f
                    )
                )

                val badge = TextView(this).apply {
                    text = "REMINDER"
                    textSize = 9f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(mutedBrown)
                    setPadding(dp(9), dp(7), dp(9), dp(7))
                    background = roundedBackground(
                        Color.WHITE,
                        12
                    )
                }

                header.addView(badge)
                card.addView(header)

                addDetailRow(card, "🐾 Pet", pet, Color.WHITE)
                addDetailRow(card, "💉 Dose", dosage, Color.WHITE)
                addDetailRow(card, "🔁 Frequency", frequency, Color.WHITE)
                addDetailRow(card, "📅 Date", date, Color.WHITE)
                addDetailRow(card, "⏰ Time", time, Color.WHITE)

                val buttons = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.END
                    setPadding(0, dp(12), 0, 0)
                }

                val editButton = Button(this).apply {
                    text = "Edit"
                    isAllCaps = false
                    textSize = 12f
                    setTextColor(mutedBrown)
                    background = roundedBackground(
                        Color.WHITE,
                        14
                    )
                    setPadding(dp(15), 0, dp(15), 0)

                    setOnClickListener {
                        showEditDialog(
                            document.id,
                            pet,
                            name,
                            dosage,
                            frequency,
                            date,
                            time
                        )
                    }
                }

                val deleteButton = Button(this).apply {
                    text = "Delete"
                    isAllCaps = false
                    textSize = 12f
                    setTextColor(Color.WHITE)
                    background = roundedBackground(
                        mutedBrown,
                        14
                    )
                    setPadding(dp(15), 0, dp(15), 0)

                    setOnClickListener {
                        confirmDelete(document.id)
                    }
                }

                val editParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    dp(42)
                )
                editParams.marginEnd = dp(9)

                buttons.addView(editButton, editParams)

                buttons.addView(
                    deleteButton,
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        dp(42)
                    )
                )

                card.addView(buttons)

                val cardParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                cardParams.bottomMargin = dp(15)

                medicineListContainer.addView(card, cardParams)
            }
        }
    }

    private fun addDetailRow(
        parent: LinearLayout,
        label: String,
        value: String,
        backgroundColor: Int
    ) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = roundedBackground(
                backgroundColor,
                13
            )
        }

        val labelView = TextView(this).apply {
            text = label
            textSize = 12f
            setTextColor(labelBrown)
        }

        val valueView = TextView(this).apply {
            text = value
            textSize = 12f
            setTextColor(darkBrown)
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.END
        }

        row.addView(
            labelView,
            LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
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

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.topMargin = dp(9)

        parent.addView(row, params)
    }

    private fun showEditDialog(
        id: String,
        pet: String,
        name: String,
        dosage: String,
        frequency: String,
        date: String,
        time: String
    ) {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(8), dp(22), dp(8))
        }

        fun addField(hintText: String, value: String): EditText {
            val field = EditText(this).apply {
                hint = hintText
                setText(value)
                textSize = 14f
            }
            layout.addView(field)
            return field
        }

        val petField = addField("Pet Name", pet)
        val nameField = addField("Medicine Name", name)
        val dosageField = addField("Dosage", dosage)
        val frequencyField = addField("Frequency", frequency)
        val dateField = addField("Date (YYYY-MM-DD)", date)
        val timeField = addField("Time (hh:mm AM/PM)", time)

        AlertDialog.Builder(this)
            .setTitle("Edit Medicine 💊")
            .setView(layout)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Update") { _, _ ->

                val newPet = petField.text.toString().trim()
                val newName = nameField.text.toString().trim()
                val newDosage = dosageField.text.toString().trim()
                val newFrequency = frequencyField.text.toString().trim()
                val newDate = dateField.text.toString().trim()
                val newTime = timeField.text.toString().trim()

                if (
                    newPet.isEmpty() || newName.isEmpty() ||
                    newDosage.isEmpty() || newFrequency.isEmpty() ||
                    newDate.isEmpty() || newTime.isEmpty()
                ) {
                    Toast.makeText(
                        this,
                        "All fields are required",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@setPositiveButton
                }

                val triggerTime = parseReminderTime(newDate, newTime)

                if (triggerTime == null ||
                    triggerTime <= System.currentTimeMillis()
                ) {
                    Toast.makeText(
                        this,
                        "Please choose a valid future date and time.",
                        Toast.LENGTH_LONG
                    ).show()
                    return@setPositiveButton
                }

                val updated = hashMapOf<String, Any>(
                    "petName" to newPet,
                    "medicineName" to newName,
                    "dosage" to newDosage,
                    "frequency" to newFrequency,
                    "date" to newDate,
                    "time" to newTime
                )

                userCollection().document(id).update(updated)
                    .addOnSuccessListener {
                        cancelReminder(id)

                        scheduleReminder(
                            id,
                            newPet,
                            newName,
                            newDosage,
                            newDate,
                            newTime
                        )

                        Toast.makeText(
                            this,
                            "Medicine updated 💜",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    .addOnFailureListener {
                        Toast.makeText(
                            this,
                            "Update failed: ${it.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
            }
            .show()
    }

    private fun confirmDelete(id: String) {
        AlertDialog.Builder(this)
            .setTitle("Delete Medicine?")
            .setMessage(
                "Are you sure you want to delete this medicine reminder?"
            )
            .setNegativeButton("Keep it", null)
            .setPositiveButton("Delete") { _, _ ->

                userCollection().document(id).delete()
                    .addOnSuccessListener {
                        cancelReminder(id)

                        Toast.makeText(
                            this,
                            "Medicine reminder deleted",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    .addOnFailureListener {
                        Toast.makeText(
                            this,
                            "Delete failed: ${it.message}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
            }
            .show()
    }
}
