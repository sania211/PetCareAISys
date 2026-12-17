
package com.example.petcareaisys

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.auth.FirebaseAuth

class DashboardActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_dashboard)

        window.statusBarColor = Color.parseColor("#FAF6F0")
        window.navigationBarColor = Color.parseColor("#FAF6F0")

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.dashboardRoot)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )
            insets
        }

        auth = FirebaseAuth.getInstance()

        // Pet Management
        findViewById<View>(R.id.btnAddPet).setOnClickListener {
            openActivity(AddPetActivity::class.java)
        }

        findViewById<View>(R.id.btnMyPets).setOnClickListener {
            openActivity(MyPetsActivity::class.java)
        }

        // Medical Records
        findViewById<View>(R.id.btnMedicalRecords).setOnClickListener {
            openActivity(MedicalRecordsActivity::class.java)
        }

        findViewById<View>(R.id.btnVaccinationRecords).setOnClickListener {
            openActivity(VaccinationRecordsActivity::class.java)
        }

        // Daily Care
        findViewById<View>(R.id.btnDailyCare).setOnClickListener {
            openActivity(DailyCareActivity::class.java)
        }

        // AI Features
        findViewById<View>(R.id.btnAIBreed).setOnClickListener {
            openOnlineAiFeature(AIBreedActivity::class.java)
        }

        findViewById<View>(R.id.btnChatbot).setOnClickListener {
            openOnlineAiFeature(ChatbotActivity::class.java)
        }

        findViewById<View>(R.id.btnPetEmotion).setOnClickListener {
            openOnlineAiFeature(PetEmotionActivity::class.java)
        }

        // Reminders
        findViewById<View>(R.id.btnMedicineReminder).setOnClickListener {
            openActivity(MedicineReminderActivity::class.java)
        }

        findViewById<View>(R.id.btnVetAppointment).setOnClickListener {
            openActivity(VetAppointmentActivity::class.java)
        }

        findViewById<View>(R.id.btnFeedingSchedule).setOnClickListener {
            openActivity(FeedingScheduleActivity::class.java)
        }

        // Pet Management Tools
        findViewById<View>(R.id.btnPetExpenses).setOnClickListener {
            openActivity(PetExpenseActivity::class.java)
        }

        findViewById<View>(R.id.btnPetGrowth).setOnClickListener {
            openActivity(PetGrowthActivity::class.java)
        }

        // PawSpin
        findViewById<View>(R.id.btnPawSpin).setOnClickListener {
            openActivity(PawSpinActivity::class.java)
        }

        // Pet Personality Quiz
        findViewById<View>(R.id.btnPetPersonalityQuiz).setOnClickListener {
            openActivity(PetPersonalityQuizActivity::class.java)
        }

        // Logout
        findViewById<View>(R.id.btnLogout).setOnClickListener {
            logout()
        }
    }

    private fun openOnlineAiFeature(activityClass: Class<*>) {
        if (!isInternetAvailable()) {
            AlertDialog.Builder(this)
                .setTitle("Internet Required")
                .setMessage("Connect to internet to access this feature.")
                .setPositiveButton("OK", null)
                .show()
            return
        }
        openActivity(activityClass)
    }

    private fun isInternetAvailable(): Boolean {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    private fun openActivity(activityClass: Class<*>) {
        try {
            startActivity(Intent(this, activityClass))
        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Unable to open this feature: ${e.localizedMessage}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun logout() {
        auth.signOut()
        SessionManager.clearSession(this)

        val intent = Intent(this, LoginActivity::class.java)

        intent.flags =
            Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK

        startActivity(intent)
        finish()
    }
}
