
package com.example.petcareaisys

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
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

class LoginActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_login)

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

        val etEmail = findViewById<EditText>(R.id.etEmail)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val btnLogin = findViewById<Button>(R.id.btnLogin)
        val tvCreateAccount = findViewById<TextView>(R.id.tvCreateAccount)

        btnLogin.setOnClickListener {

            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString()

            when {
                email.isEmpty() -> {
                    etEmail.error = "Please enter your email"
                }

                !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> {
                    etEmail.error = "Enter a valid email address"
                }

                password.isEmpty() -> {
                    etPassword.error = "Please enter your password"
                }

                else -> {
                    btnLogin.isEnabled = false

                    if (isInternetAvailable()) {
                        auth.signInWithEmailAndPassword(email, password)
                            .addOnCompleteListener(this) { task ->
                                if (task.isSuccessful) {
                                    val user = auth.currentUser
                                    if (user != null) {
                                        val displayName = user.displayName ?: email.substringBefore("@")
                                        LocalAuthDbHelper(this)
                                            .saveOrUpdateUser(user.uid, displayName, email, password)
                                        SessionManager.saveSession(this, user.uid, email, displayName)
                                    }

                                    Toast.makeText(
                                        this,
                                        "Login successful!",
                                        Toast.LENGTH_SHORT
                                    ).show()

                                    navigateToDashboard()
                                } else {
                                    // Fallback to local SQLite if offline/network error
                                    if (!tryOfflineLogin(email, password)) {
                                        btnLogin.isEnabled = true
                                        Toast.makeText(
                                            this,
                                            task.exception?.localizedMessage
                                                ?: "Login failed",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            }
                    } else {
                        if (!tryOfflineLogin(email, password)) {
                            btnLogin.isEnabled = true
                            Toast.makeText(
                                this,
                                "No internet. Offline login requires an account previously created or logged in on this device.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
            }
        }

        tvCreateAccount.setOnClickListener {
            startActivity(Intent(this, SignupActivity::class.java))
        }
    }

    private fun tryOfflineLogin(email: String, password: String): Boolean {
        val localUser = LocalAuthDbHelper(this).verifyUser(email, password) ?: return false
        SessionManager.saveSession(this, localUser.uid, localUser.email, localUser.name)
        Toast.makeText(
            this,
            "Logged in offline!",
            Toast.LENGTH_SHORT
        ).show()
        navigateToDashboard()
        return true
    }

    private fun navigateToDashboard() {
        val intent = Intent(this, DashboardActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    private fun isInternetAvailable(): Boolean {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }
}
