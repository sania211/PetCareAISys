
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

        val btnAddPet = findViewById<Button>(R.id.btnAddPet)
        val btnMyPets = findViewById<Button>(R.id.btnMyPets)
        val btnMedicalRecords = findViewById<Button>(R.id.btnMedicalRecords)
        val btnVaccinationRecords =
            findViewById<Button>(R.id.btnVaccinationRecords)
        val btnDailyCare = findViewById<Button>(R.id.btnDailyCare)
        val btnAIBreed = findViewById<Button>(R.id.btnAIBreed)
        val btnChatbot = findViewById<Button>(R.id.btnChatbot)
        val btnLogout = findViewById<Button>(R.id.btnLogout)

        btnAddPet.setOnClickListener {
            startActivity(Intent(this, AddPetActivity::class.java))
        }

        btnMyPets.setOnClickListener {
            startActivity(Intent(this, MyPetsActivity::class.java))
        }

        btnMedicalRecords.setOnClickListener {
            startActivity(Intent(this, MedicalRecordsActivity::class.java))
        }

        btnVaccinationRecords.setOnClickListener {
            startActivity(
                Intent(this, VaccinationRecordsActivity::class.java)
            )
        }

        btnDailyCare.setOnClickListener {
            startActivity(Intent(this, DailyCareActivity::class.java))
        }

        btnAIBreed.setOnClickListener {
            startActivity(Intent(this, AIBreedActivity::class.java))
        }

        // Open AI Pet Care Chatbot
        btnChatbot.setOnClickListener {
            startActivity(Intent(this, ChatbotActivity::class.java))
        }

        btnLogout.setOnClickListener {
            auth.signOut()

            Toast.makeText(
                this,
                "Logged out successfully",
                Toast.LENGTH_SHORT
            ).show()

            val intent = Intent(this, LoginActivity::class.java)

            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK

            startActivity(intent)
            finish()
        }
    }
}
