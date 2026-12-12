
package com.example.petcareaisys

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

class DashboardActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dashboard)

        auth = FirebaseAuth.getInstance()

        // Pet Management
        findViewById<Button>(R.id.btnAddPet).setOnClickListener {
            openActivity(AddPetActivity::class.java)
        }

        findViewById<Button>(R.id.btnMyPets).setOnClickListener {
            openActivity(MyPetsActivity::class.java)
        }

        // Medical Records
        findViewById<Button>(R.id.btnMedicalRecords).setOnClickListener {
            openActivity(MedicalRecordsActivity::class.java)
        }

        findViewById<Button>(R.id.btnVaccinationRecords).setOnClickListener {
            openActivity(VaccinationRecordsActivity::class.java)
        }

        // Daily Care
        findViewById<Button>(R.id.btnDailyCare).setOnClickListener {
            openActivity(DailyCareActivity::class.java)
        }

        // AI Features
        findViewById<Button>(R.id.btnAIBreed).setOnClickListener {
            openActivity(AIBreedActivity::class.java)
        }

        findViewById<Button>(R.id.btnChatbot).setOnClickListener {
            openActivity(ChatbotActivity::class.java)
        }

        findViewById<Button>(R.id.btnPetEmotion).setOnClickListener {
            openActivity(PetEmotionActivity::class.java)
        }

        // Reminders
        findViewById<Button>(R.id.btnMedicineReminder).setOnClickListener {
            openActivity(MedicineReminderActivity::class.java)
        }

        findViewById<Button>(R.id.btnVetAppointment).setOnClickListener {
            openActivity(VetAppointmentActivity::class.java)
        }

        findViewById<Button>(R.id.btnFeedingSchedule).setOnClickListener {
            openActivity(FeedingScheduleActivity::class.java)
        }

        // Pet Management Tools
        findViewById<Button>(R.id.btnPetExpenses).setOnClickListener {
            openActivity(PetExpenseActivity::class.java)
        }

        findViewById<Button>(R.id.btnPetGrowth).setOnClickListener {
            openActivity(PetGrowthActivity::class.java)
        }

        // PawSpin
        findViewById<Button>(R.id.btnPawSpin).setOnClickListener {
            openActivity(PawSpinActivity::class.java)
        }

        // Pet Personality Quiz
        findViewById<Button>(R.id.btnPetPersonalityQuiz).setOnClickListener {
            openActivity(PetPersonalityQuizActivity::class.java)
        }

        // Logout
        findViewById<Button>(R.id.btnLogout).setOnClickListener {
            logout()
        }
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

        val intent = Intent(this, LoginActivity::class.java)

        intent.flags =
            Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK

        startActivity(intent)
        finish()
    }
}
