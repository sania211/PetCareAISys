
package com.example.petcareaisys

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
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
    private lateinit var tvExpenseEmpty: TextView
    private lateinit var expenseListContainer: LinearLayout

    private var selectedDate = ""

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
        tvExpenseEmpty = findViewById(R.id.tvExpenseEmpty)
        expenseListContainer = findViewById(R.id.expenseListContainer)

        val categories = listOf(
            "Food",
            "Medicine",
            "Veterinary",
            "Grooming",
            "Accessories",
            "Other"
        )

        spinnerCategory.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            categories
        )

        selectedDate = SimpleDateFormat(
            "dd MMM yyyy",
            Locale.getDefault()
        ).format(Calendar.getInstance().time)

        btnExpenseDate.text = selectedDate

        btnExpenseDate.setOnClickListener {
            val calendar = Calendar.getInstance()

            DatePickerDialog(
                this,
                { _, year, month, day ->
                    selectedDate = String.format(
                        Locale.getDefault(),
                        "%02d %s %d",
                        day,
                        SimpleDateFormat(
                            "MMM",
                            Locale.getDefault()
                        ).format(
                            Calendar.getInstance().apply {
                                set(year, month, day)
                            }.time
                        ),
                        year
                    )
                    btnExpenseDate.text = selectedDate
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        btnSaveExpense.setOnClickListener {
            saveExpense()
        }

        loadExpenses()
    }

    private fun saveExpense() {

        val uid = auth.currentUser?.uid

        if (uid == null) {
            Toast.makeText(this, "Please login again", Toast.LENGTH_SHORT).show()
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
                "Please fill all fields",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        if (amount == null || amount <= 0) {
            etAmount.error = "Enter a valid amount"
            return
        }

        btnSaveExpense.isEnabled = false

        val expense = hashMapOf(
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

                btnSaveExpense.isEnabled = true
                loadExpenses()
            }
            .addOnFailureListener { error ->
                btnSaveExpense.isEnabled = true
                Toast.makeText(
                    this,
                    "Error: ${error.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun loadExpenses() {

        val uid = auth.currentUser?.uid ?: return

        db.collection("users")
            .document(uid)
            .collection("pet_expenses")
            .get()
            .addOnSuccessListener { documents ->

                expenseListContainer.removeAllViews()

                var total = 0.0

                val expenses = documents.documents.sortedByDescending {
                    it.getLong("createdAt") ?: 0L
                }

                for (document in expenses) {

                    val amount = document.getDouble("amount") ?: 0.0
                    total += amount

                    val petName = document.getString("petName") ?: ""
                    val title = document.getString("title") ?: ""
                    val category = document.getString("category") ?: ""
                    val date = document.getString("date") ?: ""

                    val card = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(20, 18, 20, 18)
                        setBackgroundResource(R.drawable.bg_dashboard_card)
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        ).apply {
                            bottomMargin = 14
                        }
                    }

                    val details = TextView(this).apply {
                        text = "🐾 $petName\n$title\nCategory: $category\nDate: $date\nAmount: Rs. ${
                            String.format(Locale.getDefault(), "%.2f", amount)
                        }"
                        textSize = 15f
                        setTextColor(android.graphics.Color.rgb(36, 84, 61))
                        setLineSpacing(7f, 1f)
                    }

                    val deleteButton = Button(this).apply {
                        text = "Delete Expense"
                        isAllCaps = false
                        setOnClickListener {
                            deleteExpense(document.id)
                        }
                    }

                    card.addView(details)
                    card.addView(deleteButton)
                    expenseListContainer.addView(card)
                }

                tvTotalExpenses.text = "Total Expenses: Rs. ${
                    String.format(Locale.getDefault(), "%.2f", total)
                }"

                tvExpenseEmpty.visibility =
                    if (expenses.isEmpty()) View.VISIBLE else View.GONE
            }
            .addOnFailureListener {
                Toast.makeText(
                    this,
                    "Unable to load expenses",
                    Toast.LENGTH_SHORT
                ).show()
            }
    }

    private fun deleteExpense(documentId: String) {

        val uid = auth.currentUser?.uid ?: return

        db.collection("users")
            .document(uid)
            .collection("pet_expenses")
            .document(documentId)
            .delete()
            .addOnSuccessListener {
                Toast.makeText(
                    this,
                    "Expense deleted",
                    Toast.LENGTH_SHORT
                ).show()
                loadExpenses()
            }
            .addOnFailureListener {
                Toast.makeText(
                    this,
                    "Could not delete expense",
                    Toast.LENGTH_SHORT
                ).show()
            }
    }
}
