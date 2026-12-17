
package com.example.petcareaisys

import android.Manifest
import android.app.TimePickerDialog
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
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Calendar
import java.util.Locale

class FeedingScheduleActivity : AppCompatActivity() {

    private lateinit var etPetName: EditText
    private lateinit var etMealName: EditText
    private lateinit var etFoodName: EditText
    private lateinit var etQuantity: EditText
    private lateinit var btnSelectTime: Button
    private lateinit var btnSaveMeal: Button
    private lateinit var tvEmpty: TextView
    private lateinit var listContainer: LinearLayout

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    private val darkBrown = Color.parseColor("#3B2618")
    private val mediumBrown = Color.parseColor("#806B5B")
    private val cream = Color.parseColor("#FFF5E9")

    private var selectedHour = -1
    private var selectedMinute = -1

    private val collection
        get() = db.collection("users")
            .document(auth.currentUser?.uid ?: "")
            .collection("feeding_schedules")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_feeding_schedule)

        etPetName = findViewById(R.id.etFeedingPetName)
        etMealName = findViewById(R.id.etMealName)
        etFoodName = findViewById(R.id.etFoodName)
        etQuantity = findViewById(R.id.etFoodQuantity)
        btnSelectTime = findViewById(R.id.btnSelectMealTime)
        btnSaveMeal = findViewById(R.id.btnSaveMeal)
        tvEmpty = findViewById(R.id.tvFeedingEmpty)
        listContainer = findViewById(R.id.feedingListContainer)

        // Dark brown Save button - same as Daily Care
        btnSaveMeal.backgroundTintList =
            ColorStateList.valueOf(darkBrown)
        btnSaveMeal.setTextColor(cream)

        // Muted brown Time button
        btnSelectTime.backgroundTintList =
            ColorStateList.valueOf(mediumBrown)
        btnSelectTime.setTextColor(Color.WHITE)

        requestNotificationPermission()

        btnSelectTime.setOnClickListener {
            showTimePicker()
        }

        btnSaveMeal.setOnClickListener {
            saveMeal()
        }

        loadMeals()
    }

    private fun requestNotificationPermission() {
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                101
            )
        }
    }

    private fun showTimePicker() {
        val calendar = Calendar.getInstance()

        val hour = if (selectedHour >= 0) {
            selectedHour
        } else {
            calendar.get(Calendar.HOUR_OF_DAY)
        }

        val minute = if (selectedMinute >= 0) {
            selectedMinute
        } else {
            calendar.get(Calendar.MINUTE)
        }

        TimePickerDialog(
            this,
            { _, selectedH, selectedM ->
                selectedHour = selectedH
                selectedMinute = selectedM

                val formattedTime = formatTime(selectedH, selectedM)
                btnSelectTime.text = "🕒  $formattedTime"
            },
            hour,
            minute,
            false
        ).show()
    }

    private fun formatTime(hour: Int, minute: Int): String {
        return String.format(
            Locale.getDefault(),
            "%02d:%02d %s",
            if (hour % 12 == 0) 12 else hour % 12,
            minute,
            if (hour < 12) "AM" else "PM"
        )
    }

    private fun saveMeal() {
        val petName = etPetName.text.toString().trim()
        val mealName = etMealName.text.toString().trim()
        val foodName = etFoodName.text.toString().trim()
        val quantity = etQuantity.text.toString().trim()

        if (auth.currentUser == null) {
            Toast.makeText(
                this,
                "Please login again.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        if (
            petName.isEmpty() || mealName.isEmpty() ||
            foodName.isEmpty() || quantity.isEmpty()
        ) {
            Toast.makeText(
                this,
                "Please fill all fields.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        if (selectedHour < 0 || selectedMinute < 0) {
            Toast.makeText(
                this,
                "Please select meal time.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        btnSaveMeal.isEnabled = false

        val mealData = hashMapOf<String, Any>(
            "petName" to petName,
            "mealName" to mealName,
            "foodName" to foodName,
            "quantity" to quantity,
            "hour" to selectedHour,
            "minute" to selectedMinute,
            "createdAt" to System.currentTimeMillis()
        )

        collection.add(mealData)
            .addOnSuccessListener { document ->

                FeedingReminderReceiver.scheduleReminder(
                    this,
                    document.id,
                    petName,
                    mealName,
                    foodName,
                    quantity,
                    selectedHour,
                    selectedMinute
                )

                Toast.makeText(
                    this,
                    "Meal saved and reminder scheduled!",
                    Toast.LENGTH_LONG
                ).show()

                clearForm()
                loadMeals()
                btnSaveMeal.isEnabled = true
            }
            .addOnFailureListener { error ->
                btnSaveMeal.isEnabled = true

                Toast.makeText(
                    this,
                    "Could not save meal: ${error.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun clearForm() {
        etPetName.text.clear()
        etMealName.text.clear()
        etFoodName.text.clear()
        etQuantity.text.clear()

        selectedHour = -1
        selectedMinute = -1

        btnSelectTime.text = "🕒  Select Meal Time"
    }

    private fun loadMeals() {
        if (auth.currentUser == null) return

        collection.get()
            .addOnSuccessListener { result ->

                listContainer.removeAllViews()

                val meals = result.documents.sortedByDescending {
                    it.getLong("createdAt") ?: 0L
                }

                tvEmpty.visibility =
                    if (meals.isEmpty()) View.VISIBLE else View.GONE

                meals.forEach { document ->

                    val petName = document.getString("petName") ?: ""
                    val mealName = document.getString("mealName") ?: ""
                    val foodName = document.getString("foodName") ?: ""
                    val quantity = document.getString("quantity") ?: ""
                    val hour = document.getLong("hour")?.toInt() ?: 0
                    val minute = document.getLong("minute")?.toInt() ?: 0

                    addMealCard(
                        document.id,
                        petName,
                        mealName,
                        foodName,
                        quantity,
                        hour,
                        minute
                    )
                }
            }
            .addOnFailureListener { error ->
                Toast.makeText(
                    this,
                    "Could not load feeding schedules: ${error.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun addMealCard(
        id: String,
        petName: String,
        mealName: String,
        foodName: String,
        quantity: String,
        hour: Int,
        minute: Int
    ) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(20))

            background = roundedBackground(
                "#F8F0E5",
                "#DDC8B2",
                24,
                1
            )

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, dp(8), 0, dp(16))
            }
        }

        val heading = TextView(this).apply {
            text = "🍽️  $mealName"
            textSize = 19f
            setTextColor(darkBrown)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, 0, dp(14))
        }

        card.addView(heading)

        addInfoRow(card, "🐾", "Pet Name", petName, "#F1E6D8")
        addInfoRow(card, "🍲", "Food Name", foodName, "#EFE3D3")
        addInfoRow(card, "⚖️", "Quantity", quantity, "#E9E0D2")
        addInfoRow(
            card,
            "🕒",
            "Meal Time",
            formatTime(hour, minute),
            "#F3E9DC"
        )

        val deleteButton = Button(this).apply {
            text = "Delete Meal"
            transformationMethod = null
            textSize = 14f
            setTextColor(Color.WHITE)

            background = roundedBackground(
                "#806B5B",
                "#806B5B",
                15,
                0
            )

            backgroundTintList =
                ColorStateList.valueOf(mediumBrown)

            setPadding(dp(14), dp(5), dp(14), dp(5))

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(50)
            ).apply {
                topMargin = dp(18)
            }

            setOnClickListener {
                deleteMeal(id)
            }
        }

        card.addView(deleteButton)
        listContainer.addView(card)
    }

    private fun addInfoRow(
        parent: LinearLayout,
        emoji: String,
        label: String,
        value: String,
        backgroundColor: String
    ) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(17), dp(16), dp(17))

            background = roundedBackground(
                backgroundColor,
                backgroundColor,
                17,
                0
            )

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(11)
            }
        }

        val labelView = TextView(this).apply {
            text = "$emoji  $label"
            textSize = 14f
            setTextColor(darkBrown)
            typeface = Typeface.DEFAULT_BOLD
            maxLines = 2
        }

        val valueView = TextView(this).apply {
            text = value
            textSize = 14f
            setTextColor(darkBrown)
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            maxLines = 3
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

        parent.addView(row)
    }

    private fun deleteMeal(id: String) {
        collection.document(id).delete()
            .addOnSuccessListener {

                FeedingReminderReceiver.cancelReminder(this, id)

                Toast.makeText(
                    this,
                    "Meal deleted.",
                    Toast.LENGTH_SHORT
                ).show()

                loadMeals()
            }
            .addOnFailureListener { error ->
                Toast.makeText(
                    this,
                    "Could not delete meal: ${error.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun roundedBackground(
        fillColor: String,
        strokeColor: String,
        cornerRadius: Int,
        strokeWidth: Int
    ): GradientDrawable {
        return GradientDrawable().apply {
            setColor(Color.parseColor(fillColor))
            setCornerRadius(dp(cornerRadius).toFloat())

            if (strokeWidth > 0) {
                setStroke(
                    dp(strokeWidth),
                    Color.parseColor(strokeColor)
                )
            }
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
}
