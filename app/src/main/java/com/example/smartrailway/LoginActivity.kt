package com.example.smartrailway

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class LoginActivity : AppCompatActivity() {

    // ─── Fixed Credentials ───────────────────────────────────────────────────────
    private val VALID_STATION_CODE = "SBC"
    private val VALID_STATION_MASTER_ID = "SM001"
    private val VALID_PASSWORD = "railway123"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        val stationCodeInput = findViewById<EditText>(R.id.stationCodeInput)
        val stationMasterIdInput = findViewById<EditText>(R.id.stationMasterIdInput)
        val passwordInput = findViewById<EditText>(R.id.passwordInput)
        val loginButton = findViewById<Button>(R.id.loginButton)

        loginButton.setOnClickListener {
            val enteredCode = stationCodeInput.text.toString().trim()
            val enteredMasterId = stationMasterIdInput.text.toString().trim()
            val enteredPassword = passwordInput.text.toString().trim()

            when {
                // Empty fields check
                enteredCode.isEmpty() -> {
                    stationCodeInput.error = "Please enter Station Code"
                    stationCodeInput.requestFocus()
                }

                enteredMasterId.isEmpty() -> {
                    stationMasterIdInput.error = "Please enter Station Master ID"
                    stationMasterIdInput.requestFocus()
                }

                enteredPassword.isEmpty() -> {
                    passwordInput.error = "Please enter Password"
                    passwordInput.requestFocus()
                }

                // Credentials check
                enteredCode == VALID_STATION_CODE &&
                        enteredMasterId == VALID_STATION_MASTER_ID &&
                        enteredPassword == VALID_PASSWORD -> {
                    // ✅ Login success
                    Toast.makeText(this, "✅ Welcome, Station Master!", Toast.LENGTH_SHORT).show()
                    startActivity(Intent(this, DashboardActivity::class.java))
                    finish()
                }

                // Wrong credentials
                else -> {
                    Toast.makeText(
                        this,
                        "❌ Invalid credentials. Please try again.",
                        Toast.LENGTH_LONG
                    ).show()
                    passwordInput.text.clear()
                    passwordInput.requestFocus()
                }
            }
        }
    }
}