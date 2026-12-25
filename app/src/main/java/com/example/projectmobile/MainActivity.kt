package com.example.projectmobile

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val sharedPreferences = getSharedPreferences("LoginPrefs", Context.MODE_PRIVATE)

        // 1. Check if the user is already logged in (Remember me was checked)
        val isLoggedIn = sharedPreferences.getBoolean("isLoggedIn", false)
        if (isLoggedIn) {
            val role = sharedPreferences.getString("Role", "Customer")
            val intent = if (role == "Admin") {
                Intent(this, AdminMenuActivity::class.java)
            } else {
                Intent(this, CustomerMenuActivity::class.java)
            }
            startActivity(intent)
            finish()
            return
        }

        setContentView(R.layout.activity_main)

        val usernameInput = findViewById<EditText>(R.id.usernameInput)
        val passwordInput = findViewById<EditText>(R.id.passwordInput)
        val rememberMeCheckbox = findViewById<CheckBox>(R.id.rememberMeCheckbox)
        val loginButton = findViewById<Button>(R.id.loginButton)
        val signUpRedirectText = findViewById<TextView>(R.id.signUpRedirectText)

        loginButton.setOnClickListener {
            val username = usernameInput.text.toString().trim()
            val password = passwordInput.text.toString()
            val isRememberChecked = rememberMeCheckbox.isChecked

            if (username.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Please enter username and password", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val editor = sharedPreferences.edit()

            // Check for Hardcoded Admin Account
            if (username == "admin" && password == "admin123") {
                editor.putString("Username", username)
                editor.putString("Role", "Admin")
                editor.putBoolean("isLoggedIn", isRememberChecked)
                editor.apply()

                val intent = Intent(this, AdminMenuActivity::class.java)
                startActivity(intent)
                finish()
                return@setOnClickListener
            }

            // Verify with registered customer credentials
            val registeredUsername = sharedPreferences.getString("RegisteredUsername", "")
            val registeredPassword = sharedPreferences.getString("RegisteredPassword", "")

            if (username == registeredUsername && password == registeredPassword) {
                // Successful Customer login
                editor.putString("Username", username)
                editor.putString("Role", "Customer")
                editor.putBoolean("isLoggedIn", isRememberChecked)
                editor.apply()

                val intent = Intent(this, CustomerMenuActivity::class.java)
                startActivity(intent)
                finish()
            } else {
                Toast.makeText(this, "Invalid username or password", Toast.LENGTH_SHORT).show()
            }
        }

        signUpRedirectText.setOnClickListener {
            val intent = Intent(this, SignUpActivity::class.java)
            startActivity(intent)
            finish()
        }
    }
}