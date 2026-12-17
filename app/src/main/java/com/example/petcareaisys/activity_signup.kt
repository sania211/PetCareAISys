
package com.example.petcareaisys

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest

class SignupActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_signup)

        auth = FirebaseAuth.getInstance()

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )
            insets
        }

        val etFullName = findViewById<EditText>(R.id.etFullName)
        val etEmail = findViewById<EditText>(R.id.etSignupEmail)
        val etPassword = findViewById<EditText>(R.id.etSignupPassword)
        val etConfirmPassword = findViewById<EditText>(R.id.etConfirmPassword)

        val btnCreateAccount = findViewById<Button>(R.id.btnCreateAccount)
        val tvAlreadyAccount = findViewById<TextView>(R.id.tvAlreadyAccount)

        btnCreateAccount.setOnClickListener {

            val name = etFullName.text.toString().trim()
            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString()
            val confirmPassword = etConfirmPassword.text.toString()

            when {
                name.isEmpty() -> {
                    etFullName.error = "Please enter your full name"
                }

                email.isEmpty() -> {
                    etEmail.error = "Please enter your email"
                }

                !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> {
                    etEmail.error = "Enter a valid email address"
                }

                password.length < 8 -> {
                    etPassword.error = "Password must be at least 8 characters"
                }

                confirmPassword.isEmpty() -> {
                    etConfirmPassword.error = "Please confirm your password"
                }

                password != confirmPassword -> {
                    etConfirmPassword.error = "Passwords do not match"
                }

                else -> {
                    btnCreateAccount.isEnabled = false

                    auth.createUserWithEmailAndPassword(email, password)
                        .addOnCompleteListener(this) { task ->

                            if (task.isSuccessful) {

                                val profileUpdates =
                                    UserProfileChangeRequest.Builder()
                                        .setDisplayName(name)
                                        .build()

                                auth.currentUser?.updateProfile(profileUpdates)
                                    ?.addOnCompleteListener { profileTask ->

                                        if (profileTask.isSuccessful) {
                                            val uid = auth.currentUser?.uid
                                            if (uid != null) {
                                                LocalAuthDbHelper(this)
                                                    .saveOrUpdateUser(uid, name, email, password)
                                                SessionManager.saveSession(this, uid, email, name)
                                            }

                                            Toast.makeText(
                                                this,
                                                "Account created successfully!",
                                                Toast.LENGTH_SHORT
                                            ).show()

                                            val intent = Intent(
                                                this,
                                                DashboardActivity::class.java
                                            )
                                            intent.flags =
                                                Intent.FLAG_ACTIVITY_NEW_TASK or
                                                        Intent.FLAG_ACTIVITY_CLEAR_TASK

                                            startActivity(intent)
                                            finish()
                                        } else {
                                            btnCreateAccount.isEnabled = true
                                            Toast.makeText(
                                                this,
                                                "Account created, but profile update failed.",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    }

                            } else {
                                btnCreateAccount.isEnabled = true
                                Toast.makeText(
                                    this,
                                    task.exception?.localizedMessage
                                        ?: "Signup failed",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                }
            }
        }

        tvAlreadyAccount.setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }
}
