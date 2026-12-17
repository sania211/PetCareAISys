
package com.example.petcareaisys

import android.Manifest
import android.app.AlarmManager
import android.app.DatePickerDialog
import android.app.PendingIntent
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class VetAppointmentActivity : AppCompatActivity() {

    private lateinit var etPet: EditText
    private lateinit var etVet: EditText
    private lateinit var etClinic: EditText
    private lateinit var etDate: EditText
    private lateinit var etTime: EditText
    private lateinit var etReason: EditText
    private lateinit var etNotes: EditText

    private lateinit var upcomingContainer: LinearLayout
    private lateinit var historyContainer: LinearLayout

    private lateinit var emptyUpcoming: TextView
    private lateinit var emptyHistory: TextView

    private lateinit var tvTotalAppointments: TextView
    private lateinit var tvUpcomingAppointments: TextView

    private val darkBrown = Color.parseColor("#3B2618")
    private val cream = Color.parseColor("#FFF5E9")
    private val textBrown = Color.parseColor("#49352A")
    private val mutedBrown = Color.parseColor("#806B5A")
    private val beigeCard = Color.parseColor("#F5EDE2")
    private val lightCream = Color.parseColor("#FFF9F1")
    private val beigeBorder = Color.parseColor("#DCC7B1")

    private val db by lazy {
        FirebaseFirestore.getInstance()
    }

    private val auth by lazy {
        FirebaseAuth.getInstance()
    }

    private var editingId: String? = null

    private val collection
        get() = auth.currentUser?.uid?.let {
            db.collection("users")
                .document(it)
                .collection("vet_appointments")
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_vet_appointment)

        etPet = findViewById(R.id.etAppointmentPet)
        etVet = findViewById(R.id.etVetName)
        etClinic = findViewById(R.id.etClinicName)
        etDate = findViewById(R.id.etAppointmentDate)
        etTime = findViewById(R.id.etAppointmentTime)
        etReason = findViewById(R.id.etAppointmentReason)
        etNotes = findViewById(R.id.etAppointmentNotes)

        upcomingContainer =
            findViewById(R.id.upcomingAppointmentsContainer)

        historyContainer =
            findViewById(R.id.pastAppointmentsContainer)

        emptyUpcoming =
            findViewById(R.id.tvAppointmentEmpty)

        emptyHistory =
            findViewById(R.id.tvHistoryEmpty)

        tvTotalAppointments =
            findViewById(R.id.tvTotalAppointments)

        tvUpcomingAppointments =
            findViewById(R.id.tvUpcomingAppointments)

        applyButtonTheme()

        findViewById<Button>(R.id.btnSaveAppointment)
            .setOnClickListener {
                saveAppointment()
            }

        findViewById<Button>(R.id.btnClearAppointment)
            .setOnClickListener {
                clearForm()
            }

        etDate.setOnClickListener {
            showDatePicker()
        }

        etTime.setOnClickListener {
            showTimePicker()
        }

        requestNotificationPermission()
        loadAppointments()
    }

    private fun applyButtonTheme() {
        val saveButton = findViewById<Button>(R.id.btnSaveAppointment)
        val clearButton = findViewById<Button>(R.id.btnClearAppointment)

        listOf(saveButton, clearButton).forEach { button ->
            button.backgroundTintList = null
            button.background = roundedBackground(darkBrown, 14)
            button.setTextColor(cream)
            button.isAllCaps = false
            button.typeface = Typeface.DEFAULT_BOLD
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    private fun roundedBackground(
        color: Int,
        radius: Int = 16,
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
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                301
            )
        }
    }

    private fun showDatePicker() {
        val today = Calendar.getInstance()

        DatePickerDialog(
            this,
            { _, year, month, day ->
                etDate.setText(
                    String.format(
                        Locale.getDefault(),
                        "%04d-%02d-%02d",
                        year,
                        month + 1,
                        day
                    )
                )
            },
            today.get(Calendar.YEAR),
            today.get(Calendar.MONTH),
            today.get(Calendar.DAY_OF_MONTH)
        ).apply {
            datePicker.minDate = System.currentTimeMillis() - 1000
        }.show()
    }

    private fun showTimePicker() {
        val now = Calendar.getInstance()

        TimePickerDialog(
            this,
            { _, hourOfDay, minute ->

                val hour12 = when {
                    hourOfDay == 0 -> 12
                    hourOfDay > 12 -> hourOfDay - 12
                    else -> hourOfDay
                }

                val amPm = if (hourOfDay < 12) "AM" else "PM"

                etTime.setText(
                    String.format(
                        Locale.US,
                        "%02d:%02d %s",
                        hour12,
                        minute,
                        amPm
                    )
                )
            },
            now.get(Calendar.HOUR_OF_DAY),
            now.get(Calendar.MINUTE),
            false
        ).show()
    }

    private fun getAppointmentMillis(
        date: String,
        time: String
    ): Long? {
        return try {
            val formatter = SimpleDateFormat(
                "yyyy-MM-dd hh:mm a",
                Locale.US
            )

            formatter.isLenient = false
            formatter.parse("$date $time")?.time
        } catch (e: Exception) {
            null
        }
    }

    private fun saveAppointment() {
        val pet = etPet.text.toString().trim()
        val vet = etVet.text.toString().trim()
        val clinic = etClinic.text.toString().trim()
        val date = etDate.text.toString().trim()
        val time = etTime.text.toString().trim()
        val reason = etReason.text.toString().trim()
        val notes = etNotes.text.toString().trim()

        if (
            pet.isEmpty() || vet.isEmpty() || clinic.isEmpty() ||
            date.isEmpty() || time.isEmpty() || reason.isEmpty()
        ) {
            Toast.makeText(
                this,
                "Please complete all required fields.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val appointmentMillis = getAppointmentMillis(date, time)

        if (
            appointmentMillis == null ||
            appointmentMillis <= System.currentTimeMillis()
        ) {
            Toast.makeText(
                this,
                "Please select a future appointment date and time.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val userCollection = collection

        if (userCollection == null) {
            Toast.makeText(
                this,
                "Please log in again.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val data = hashMapOf<String, Any>(
            "petName" to pet,
            "vetName" to vet,
            "clinicName" to clinic,
            "date" to date,
            "time" to time,
            "reason" to reason,
            "notes" to notes,
            "appointmentMillis" to appointmentMillis,
            "status" to "Upcoming"
        )

        val oldId = editingId

        if (oldId == null) {
            userCollection.add(data)
                .addOnSuccessListener { document ->

                    scheduleAppointment(
                        document.id,
                        pet,
                        clinic,
                        appointmentMillis
                    )

                    Toast.makeText(
                        this,
                        "Appointment booked successfully.",
                        Toast.LENGTH_SHORT
                    ).show()

                    clearForm()
                    loadAppointments()
                }
                .addOnFailureListener {
                    Toast.makeText(
                        this,
                        "Could not save appointment: ${it.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }

        } else {
            userCollection.document(oldId)
                .update(data)
                .addOnSuccessListener {

                    cancelAppointmentAlarm(oldId)

                    scheduleAppointment(
                        oldId,
                        pet,
                        clinic,
                        appointmentMillis
                    )

                    Toast.makeText(
                        this,
                        "Appointment updated successfully.",
                        Toast.LENGTH_SHORT
                    ).show()

                    clearForm()
                    loadAppointments()
                }
                .addOnFailureListener {
                    Toast.makeText(
                        this,
                        "Could not update appointment: ${it.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
        }
    }

    private fun scheduleAppointment(
        id: String,
        pet: String,
        clinic: String,
        timeMillis: Long
    ) {
        val alarmManager =
            getSystemService(Context.ALARM_SERVICE) as AlarmManager

        val intent = Intent(
            this,
            VetAppointmentReceiver::class.java
        ).apply {
            putExtra("appointmentId", id)
            putExtra("petName", pet)
            putExtra("clinicName", clinic)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            this,
            id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
        )

        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            timeMillis,
            pendingIntent
        )
    }

    private fun cancelAppointmentAlarm(id: String) {
        val intent = Intent(
            this,
            VetAppointmentReceiver::class.java
        )

        val pendingIntent = PendingIntent.getBroadcast(
            this,
            id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
        )

        val alarmManager =
            getSystemService(Context.ALARM_SERVICE) as AlarmManager

        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun loadAppointments() {
        val userCollection = collection

        upcomingContainer.removeAllViews()
        historyContainer.removeAllViews()

        if (userCollection == null) {
            emptyUpcoming.visibility = View.VISIBLE
            emptyHistory.visibility = View.VISIBLE

            emptyUpcoming.text = "Please log in to view appointments."
            emptyHistory.text = "Please log in to view appointment history."

            tvTotalAppointments.text = "0"
            tvUpcomingAppointments.text = "0"
            return
        }

        userCollection.get()
            .addOnSuccessListener { snapshot ->

                upcomingContainer.removeAllViews()
                historyContainer.removeAllViews()

                val documents = snapshot.documents

                val upcomingDocuments = documents
                    .filter {
                        (it.getString("status") ?: "Upcoming") == "Upcoming"
                    }
                    .sortedBy {
                        it.getLong("appointmentMillis") ?: Long.MAX_VALUE
                    }

                val historyDocuments = documents
                    .filter {
                        (it.getString("status") ?: "Upcoming") != "Upcoming"
                    }
                    .sortedByDescending {
                        it.getLong("appointmentMillis") ?: 0L
                    }

                tvTotalAppointments.text = documents.size.toString()
                tvUpcomingAppointments.text =
                    upcomingDocuments.size.toString()

                emptyUpcoming.visibility =
                    if (upcomingDocuments.isEmpty()) View.VISIBLE
                    else View.GONE

                emptyHistory.visibility =
                    if (historyDocuments.isEmpty()) View.VISIBLE
                    else View.GONE

                upcomingDocuments.forEachIndexed { index, document ->
                    addAppointmentCard(
                        document.id,
                        document.getString("petName") ?: "Pet",
                        document.getString("vetName") ?: "",
                        document.getString("clinicName") ?: "",
                        document.getString("date") ?: "",
                        document.getString("time") ?: "",
                        document.getString("reason") ?: "",
                        document.getString("notes") ?: "",
                        document.getString("status") ?: "Upcoming",
                        index,
                        upcomingContainer
                    )
                }

                historyDocuments.forEachIndexed { index, document ->
                    addAppointmentCard(
                        document.id,
                        document.getString("petName") ?: "Pet",
                        document.getString("vetName") ?: "",
                        document.getString("clinicName") ?: "",
                        document.getString("date") ?: "",
                        document.getString("time") ?: "",
                        document.getString("reason") ?: "",
                        document.getString("notes") ?: "",
                        document.getString("status") ?: "Completed",
                        index,
                        historyContainer
                    )
                }
            }
            .addOnFailureListener {
                Toast.makeText(
                    this,
                    "Could not load appointments: ${it.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun addAppointmentCard(
        id: String,
        pet: String,
        vet: String,
        clinic: String,
        date: String,
        time: String,
        reason: String,
        notes: String,
        status: String,
        index: Int,
        targetContainer: LinearLayout
    ) {
        val cardColor = if (targetContainer == historyContainer) {
            beigeCard
        } else {
            lightCream
        }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL

            setPadding(
                dp(18),
                dp(17),
                dp(18),
                dp(17)
            )

            background = roundedBackground(
                cardColor,
                20,
                beigeBorder
            )

            elevation = dp(2).toFloat()
        }

        val cardParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            bottomMargin = dp(16)
        }

        val title = TextView(this).apply {
            text = pet
            textSize = 19f
            setTextColor(textBrown)
            typeface = Typeface.DEFAULT_BOLD
        }

        val details = TextView(this).apply {
            text = buildString {
                append("Veterinarian: $vet\n")
                append("Clinic: $clinic\n")
                append("Date: $date\n")
                append("Time: $time\n")
                append("Reason: $reason")

                if (notes.isNotBlank()) {
                    append("\nNotes: $notes")
                }
            }

            textSize = 14f
            setTextColor(textBrown)
            setLineSpacing(dp(5).toFloat(), 1f)
            setPadding(0, dp(12), 0, dp(12))
        }

        val statusColor = when (status) {
            "Upcoming" -> Color.parseColor("#E8EFE5")
            "Completed" -> Color.parseColor("#E8EFE5")
            else -> Color.parseColor("#F1E4D9")
        }

        val statusTextColor = when (status) {
            "Upcoming", "Completed" -> Color.parseColor("#49664A")
            else -> Color.parseColor("#8B5145")
        }

        val statusText = TextView(this).apply {
            text = status
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(statusTextColor)
            setPadding(dp(12), dp(7), dp(12), dp(7))
            background = roundedBackground(statusColor, 20)
        }

        card.addView(title)
        card.addView(details)
        card.addView(statusText)

        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(14), 0, 0)
        }

        if (status == "Upcoming") {

            val editButton = createActionButton(
                "Edit",
                darkBrown,
                cream
            ) {
                fillForm(
                    id,
                    pet,
                    vet,
                    clinic,
                    date,
                    time,
                    reason,
                    notes
                )
            }

            val completeButton = createActionButton(
                "Complete",
                Color.parseColor("#E8EFE5"),
                Color.parseColor("#49664A")
            ) {
                updateStatus(id, "Completed")
            }

            val cancelButton = createActionButton(
                "Cancel",
                Color.parseColor("#F1E4D9"),
                Color.parseColor("#8B5145")
            ) {
                AlertDialog.Builder(this@VetAppointmentActivity)
                    .setTitle("Cancel Appointment")
                    .setMessage(
                        "Are you sure you want to cancel this appointment?"
                    )
                    .setNegativeButton("No", null)
                    .setPositiveButton("Yes") { _, _ ->
                        updateStatus(id, "Cancelled")
                    }
                    .show()
            }

            actions.addView(editButton, actionButtonParams())
            actions.addView(completeButton, actionButtonParams())
            actions.addView(cancelButton, actionButtonParams())

        } else {

            val deleteButton = createActionButton(
                "Delete Record",
                darkBrown,
                cream
            ) {
                AlertDialog.Builder(this@VetAppointmentActivity)
                    .setTitle("Delete Appointment")
                    .setMessage(
                        "Delete this appointment permanently?"
                    )
                    .setNegativeButton("No", null)
                    .setPositiveButton("Delete") { _, _ ->
                        deleteAppointment(id)
                    }
                    .show()
            }

            actions.addView(
                deleteButton,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(42)
                )
            )
        }

        card.addView(actions)
        targetContainer.addView(card, cardParams)
    }

    private fun actionButtonParams(): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(
            0,
            dp(42),
            1f
        ).apply {
            marginStart = dp(3)
            marginEnd = dp(3)
        }
    }

    private fun createActionButton(
        label: String,
        backgroundColor: Int,
        textColor: Int,
        onClick: () -> Unit
    ): Button {
        return Button(this).apply {
            text = label
            isAllCaps = false
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(textColor)

            backgroundTintList = null
            background = roundedBackground(
                backgroundColor,
                12
            )

            setPadding(dp(3), 0, dp(3), 0)
            minHeight = dp(42)
            minimumHeight = dp(42)

            setOnClickListener {
                onClick()
            }
        }
    }

    private fun fillForm(
        id: String,
        pet: String,
        vet: String,
        clinic: String,
        date: String,
        time: String,
        reason: String,
        notes: String
    ) {
        editingId = id

        etPet.setText(pet)
        etVet.setText(vet)
        etClinic.setText(clinic)
        etDate.setText(date)
        etTime.setText(time)
        etReason.setText(reason)
        etNotes.setText(notes)

        findViewById<Button>(R.id.btnSaveAppointment).text =
            "Update Appointment"

        Toast.makeText(
            this,
            "Edit the details and save changes.",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun updateStatus(id: String, status: String) {
        val userCollection = collection ?: return

        userCollection.document(id)
            .update("status", status)
            .addOnSuccessListener {

                if (status != "Upcoming") {
                    cancelAppointmentAlarm(id)
                }

                Toast.makeText(
                    this,
                    "Appointment marked $status.",
                    Toast.LENGTH_SHORT
                ).show()

                loadAppointments()
            }
            .addOnFailureListener {
                Toast.makeText(
                    this,
                    "Update failed: ${it.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun deleteAppointment(id: String) {
        val userCollection = collection ?: return

        userCollection.document(id)
            .delete()
            .addOnSuccessListener {

                cancelAppointmentAlarm(id)

                Toast.makeText(
                    this,
                    "Appointment deleted.",
                    Toast.LENGTH_SHORT
                ).show()

                loadAppointments()
            }
            .addOnFailureListener {
                Toast.makeText(
                    this,
                    "Delete failed: ${it.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun clearForm() {
        editingId = null

        etPet.text.clear()
        etVet.text.clear()
        etClinic.text.clear()
        etDate.text.clear()
        etTime.text.clear()
        etReason.text.clear()
        etNotes.text.clear()

        findViewById<Button>(R.id.btnSaveAppointment).text =
            "Save Appointment"
    }
}
