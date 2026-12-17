
package com.example.petcareaisys

import android.app.DatePickerDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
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

class PetExpenseActivity : AppCompatActivity() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    private lateinit var etPetName: EditText
    private lateinit var etExpenseTitle: EditText
    private lateinit var etAmount: EditText
    private lateinit var spinnerCategory: Spinner

    private lateinit var btnExpenseDate: Button
    private lateinit var btnSaveExpense: Button

    private lateinit var tvTotalExpenses: TextView
    private lateinit var tvMonthlyExpenses: TextView
    private lateinit var tvAverageExpense: TextView
    private lateinit var tvExpenseEmpty: TextView

    private lateinit var expenseListContainer: LinearLayout
    private lateinit var categoryBreakdownContainer: LinearLayout

    private var selectedDate = ""

    private val categories = listOf(
        "Food",
        "Medicine",
        "Veterinary",
        "Grooming",
        "Accessories",
        "Other"
    )

    private val categoryColors = listOf(
        Color.rgb(190, 111, 76),
        Color.rgb(169, 111, 79),
        Color.rgb(207, 158, 104),
        Color.rgb(160, 119, 91),
        Color.rgb(139, 105, 83),
        Color.rgb(153, 129, 109)
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pet_expense)

        etPetName = findViewById(R.id.etExpensePetName)
        etExpenseTitle = findViewById(R.id.etExpenseTitle)
        etAmount = findViewById(R.id.etExpenseAmount)
        spinnerCategory = findViewById(R.id.spinnerExpenseCategory)

        btnExpenseDate = findViewById(R.id.btnExpenseDate)
        btnSaveExpense = findViewById(R.id.btnSaveExpense)

        tvTotalExpenses = findViewById(R.id.tvTotalExpenses)
        tvMonthlyExpenses = findViewById(R.id.tvMonthlyExpenses)
        tvAverageExpense = findViewById(R.id.tvAverageExpense)
        tvExpenseEmpty = findViewById(R.id.tvExpenseEmpty)

        expenseListContainer = findViewById(R.id.expenseListContainer)
        categoryBreakdownContainer =
            findViewById(R.id.categoryBreakdownContainer)

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            categories
        )

        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        spinnerCategory.adapter = adapter

        selectedDate = SimpleDateFormat(
            "dd MMM yyyy",
            Locale.getDefault()
        ).format(Calendar.getInstance().time)

        btnExpenseDate.text = "📅  $selectedDate"

        // Prevent Android theme from applying green button tint.
        btnExpenseDate.backgroundTintList = null
        btnSaveExpense.backgroundTintList = null

        btnExpenseDate.setOnClickListener {
            showDatePicker()
        }

        btnSaveExpense.setOnClickListener {
            saveExpense()
        }

        loadExpenses()
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    private fun formatAmount(amount: Double): String {
        return "Rs. " + String.format(
            Locale.US,
            "%,.2f",
            amount
        )
    }

    private fun showDatePicker() {
        val calendar = Calendar.getInstance()

        DatePickerDialog(
            this,
            { _, year, month, day ->
                val selectedCalendar = Calendar.getInstance().apply {
                    set(year, month, day)
                }

                selectedDate = SimpleDateFormat(
                    "dd MMM yyyy",
                    Locale.getDefault()
                ).format(selectedCalendar.time)

                btnExpenseDate.text = "📅  $selectedDate"
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun saveExpense() {
        val uid = SessionManager.getUid(this)

        if (uid == null) {
            Toast.makeText(
                this,
                "Please login again.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val petName = etPetName.text.toString().trim()
        val title = etExpenseTitle.text.toString().trim()
        val amountText = etAmount.text.toString().trim()
        val amount = amountText.toDoubleOrNull()
        val category = spinnerCategory.selectedItem.toString()

        if (petName.isEmpty() || title.isEmpty() || amountText.isEmpty()) {
            Toast.makeText(
                this,
                "Please fill all fields.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        if (amount == null || !amount.isFinite() || amount <= 0) {
            etAmount.error = "Enter a valid amount"
            return
        }

        btnSaveExpense.isEnabled = false
        btnSaveExpense.text = "Saving..."
        btnSaveExpense.backgroundTintList = null

        val expense = hashMapOf<String, Any>(
            "petName" to petName,
            "title" to title,
            "amount" to amount,
            "category" to category,
            "date" to selectedDate,
            "createdAt" to System.currentTimeMillis()
        )

        db.collection("users")
            .document(uid)
            .collection("pet_expenses")
            .add(expense)
            .addOnSuccessListener {

                Toast.makeText(
                    this,
                    "Expense saved successfully!",
                    Toast.LENGTH_SHORT
                ).show()

                etPetName.text.clear()
                etExpenseTitle.text.clear()
                etAmount.text.clear()
                spinnerCategory.setSelection(0)

                selectedDate = SimpleDateFormat(
                    "dd MMM yyyy",
                    Locale.getDefault()
                ).format(Calendar.getInstance().time)

                btnExpenseDate.text = "📅  $selectedDate"

                btnSaveExpense.isEnabled = true
                btnSaveExpense.text = "＋  Save Expense"

                loadExpenses()
            }
            .addOnFailureListener { error ->

                btnSaveExpense.isEnabled = true
                btnSaveExpense.text = "＋  Save Expense"

                Toast.makeText(
                    this,
                    "Error: ${error.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun loadExpenses() {
        val uid = SessionManager.getUid(this)

        if (uid == null) {
            tvExpenseEmpty.visibility = View.VISIBLE
            tvExpenseEmpty.text = "Please login to view expenses."
            return
        }

        db.collection("users")
            .document(uid)
            .collection("pet_expenses")
            .get()
            .addOnSuccessListener { documents ->

                expenseListContainer.removeAllViews()
                categoryBreakdownContainer.removeAllViews()

                val expenses = documents.documents.sortedByDescending {
                    it.getLong("createdAt") ?: 0L
                }

                var total = 0.0
                var monthlyTotal = 0.0

                val categoryTotals = mutableMapOf<String, Double>()

                val currentCalendar = Calendar.getInstance()
                val currentMonth = currentCalendar.get(Calendar.MONTH)
                val currentYear = currentCalendar.get(Calendar.YEAR)

                for (document in expenses) {
                    val amount = (document.get("amount") as? Number)
                        ?.toDouble() ?: 0.0

                    val category =
                        document.getString("category") ?: "Other"

                    val date =
                        document.getString("date") ?: ""

                    total += amount

                    categoryTotals[category] =
                        (categoryTotals[category] ?: 0.0) + amount

                    try {
                        val dateFormat = SimpleDateFormat(
                            "dd MMM yyyy",
                            Locale.getDefault()
                        )

                        dateFormat.isLenient = false

                        val parsedDate = dateFormat.parse(date)

                        if (parsedDate != null) {
                            val expenseCalendar = Calendar.getInstance()
                            expenseCalendar.time = parsedDate

                            if (
                                expenseCalendar.get(Calendar.MONTH) == currentMonth &&
                                expenseCalendar.get(Calendar.YEAR) == currentYear
                            ) {
                                monthlyTotal += amount
                            }
                        }
                    } catch (_: Exception) {
                        // Ignore invalid legacy dates.
                    }
                }

                tvTotalExpenses.text = formatAmount(total)
                tvMonthlyExpenses.text = formatAmount(monthlyTotal)

                val average = if (expenses.isNotEmpty()) {
                    total / expenses.size
                } else {
                    0.0
                }

                tvAverageExpense.text = formatAmount(average)

                showCategoryBreakdown(categoryTotals, total)

                tvExpenseEmpty.visibility =
                    if (expenses.isEmpty()) View.VISIBLE else View.GONE

                expenses.forEachIndexed { index, document ->

                    val amount = (document.get("amount") as? Number)
                        ?.toDouble() ?: 0.0

                    val petName =
                        document.getString("petName") ?: "Pet"

                    val title =
                        document.getString("title") ?: ""

                    val category =
                        document.getString("category") ?: "Other"

                    val date =
                        document.getString("date") ?: ""

                    addExpenseCard(
                        document.id,
                        petName,
                        title,
                        amount,
                        category,
                        date,
                        index
                    )
                }
            }
            .addOnFailureListener {
                Toast.makeText(
                    this,
                    "Unable to load expenses: ${it.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun showCategoryBreakdown(
        categoryTotals: Map<String, Double>,
        total: Double
    ) {
        if (categoryTotals.isEmpty()) {
            val empty = TextView(this).apply {
                text = "Your category spending will appear here."
                textSize = 13f
                setTextColor(Color.rgb(139, 117, 101))
                gravity = Gravity.CENTER
                setPadding(0, dp(15), 0, dp(10))
            }

            categoryBreakdownContainer.addView(empty)
            return
        }

        categories.forEachIndexed { index, category ->

            val amount = categoryTotals[category] ?: 0.0
            if (amount <= 0.0) return@forEachIndexed

            val percentage = if (total > 0) {
                (amount / total * 100).toInt().coerceIn(0, 100)
            } else {
                0
            }

            val row = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(0, dp(7), 0, dp(7))
            }

            val heading = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val categoryName = TextView(this).apply {
                text = category
                textSize = 13f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.rgb(73, 53, 42))
            }

            val amountText = TextView(this).apply {
                text = "${formatAmount(amount)}  •  $percentage%"
                textSize = 11f
                setTextColor(Color.rgb(139, 117, 101))
                gravity = Gravity.END
            }

            heading.addView(
                categoryName,
                LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                )
            )

            heading.addView(amountText)

            val track = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                background = roundedBackground(
                    Color.rgb(231, 218, 204),
                    20
                )
                clipToOutline = true
            }

            val fill = View(this).apply {
                background = roundedBackground(
                    categoryColors[index % categoryColors.size],
                    20
                )
            }

            track.addView(
                fill,
                LinearLayout.LayoutParams(
                    0,
                    dp(7),
                    percentage.coerceAtLeast(1).toFloat()
                )
            )

            if (percentage < 100) {
                track.addView(
                    View(this),
                    LinearLayout.LayoutParams(
                        0,
                        dp(7),
                        (100 - percentage).coerceAtLeast(1).toFloat()
                    )
                )
            }

            row.addView(heading)

            row.addView(
                track,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(7)
                ).apply {
                    topMargin = dp(8)
                }
            )

            categoryBreakdownContainer.addView(row)
        }
    }

    private fun roundedBackground(
        color: Int,
        radius: Int
    ): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }
    }

    private fun addExpenseCard(
        documentId: String,
        petName: String,
        title: String,
        amount: Double,
        category: String,
        date: String,
        index: Int
    ) {
        val cardColors = listOf(
            Color.rgb(247, 229, 215),
            Color.rgb(231, 235, 219),
            Color.rgb(244, 232, 213),
            Color.rgb(237, 224, 211)
        )

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(17), dp(16), dp(17), dp(16))
            background = roundedBackground(
                cardColors[index % cardColors.size],
                19
            )
            elevation = dp(2).toFloat()
        }

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            bottomMargin = dp(12)
        }

        val topRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val categoryIcon = when (category) {
            "Food" -> "🍖"
            "Medicine" -> "💊"
            "Veterinary" -> "🩺"
            "Grooming" -> "🛁"
            "Accessories" -> "🧸"
            else -> "🐾"
        }

        val icon = TextView(this).apply {
            text = categoryIcon
            textSize = 24f
            gravity = Gravity.CENTER
            setBackgroundColor(Color.TRANSPARENT)
        }

        val nameColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(11), 0, 0, 0)
        }

        val expenseTitle = TextView(this).apply {
            text = title
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(73, 53, 42))
        }

        val petText = TextView(this).apply {
            text = "$petName  •  $category"
            textSize = 11f
            setTextColor(Color.rgb(125, 102, 83))
            setPadding(0, dp(4), 0, 0)
        }

        nameColumn.addView(expenseTitle)
        nameColumn.addView(petText)

        topRow.addView(icon)

        topRow.addView(
            nameColumn,
            LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
        )

        val amountText = TextView(this).apply {
            text = formatAmount(amount)
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(151, 79, 49))
        }

        val dateText = TextView(this).apply {
            text = "📅  $date"
            textSize = 12f
            setTextColor(Color.rgb(125, 102, 83))
            setPadding(0, dp(13), 0, dp(7))
        }

        val deleteButton = Button(this).apply {
            text = "Delete Expense"
            isAllCaps = false
            textSize = 12f
            setTextColor(Color.WHITE)
            background = roundedBackground(
                Color.rgb(112, 69, 47),
                12
            )
            backgroundTintList = null
            setPadding(dp(12), 0, dp(12), 0)
            minHeight = dp(39)
            minimumHeight = dp(39)

            setOnClickListener {
                confirmDelete(documentId)
            }
        }

        card.addView(topRow)
        card.addView(amountText)
        card.addView(dateText)

        card.addView(
            deleteButton,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(40)
            )
        )

        expenseListContainer.addView(card, params)
    }

    private fun confirmDelete(documentId: String) {
        AlertDialog.Builder(this)
            .setTitle("Delete Expense")
            .setMessage("Are you sure you want to delete this expense?")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete") { _, _ ->
                deleteExpense(documentId)
            }
            .show()
    }

    private fun deleteExpense(documentId: String) {
        val uid = SessionManager.getUid(this) ?: return

        db.collection("users")
            .document(uid)
            .collection("pet_expenses")
            .document(documentId)
            .delete()
            .addOnSuccessListener {
                Toast.makeText(
                    this,
                    "Expense deleted successfully.",
                    Toast.LENGTH_SHORT
                ).show()

                loadExpenses()
            }
            .addOnFailureListener {
                Toast.makeText(
                    this,
                    "Could not delete expense: ${it.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }
}
