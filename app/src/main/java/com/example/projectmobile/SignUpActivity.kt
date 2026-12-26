package com.example.projectmobile

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Patterns
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.projectmobile.data.QuickBiteRepository
import kotlinx.coroutines.launch
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout

class SignUpActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeManager.applySavedTheme(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sign_up)

        val usernameLayout = findViewById<TextInputLayout>(R.id.usernameLayout)
        val emailLayout = findViewById<TextInputLayout>(R.id.emailLayout)
        val passwordLayout = findViewById<TextInputLayout>(R.id.passwordLayout)
        val confirmPasswordLayout = findViewById<TextInputLayout>(R.id.confirmPasswordLayout)
        val usernameInput = findViewById<TextInputEditText>(R.id.usernameInput)
        val emailInput = findViewById<TextInputEditText>(R.id.emailInput)
        val passwordInput = findViewById<TextInputEditText>(R.id.passwordInput)
        val confirmPasswordInput = findViewById<TextInputEditText>(R.id.confirmPasswordInput)
        val signUpButton = findViewById<Button>(R.id.signUpButton)
        val loginRedirectText = findViewById<TextView>(R.id.loginRedirectText)

        val ruleLengthText = findViewById<TextView>(R.id.ruleLengthText)
        val ruleUpperText = findViewById<TextView>(R.id.ruleUpperText)
        val ruleLowerText = findViewById<TextView>(R.id.ruleLowerText)
        val ruleDigitText = findViewById<TextView>(R.id.ruleDigitText)
        val ruleSpecialText = findViewById<TextView>(R.id.ruleSpecialText)

        fun updateRule(view: TextView, labelRes: Int, passed: Boolean) {
            val prefix = if (passed) "✓  " else "○  "
            val colorRes = if (passed) R.color.qb_status_completed_text else R.color.qb_ink_muted
            view.text = prefix + getString(labelRes)
            view.setTextColor(ContextCompat.getColor(this, colorRes))
        }

        fun refreshPasswordChecklist(password: String) {
            val result = PasswordValidator.validate(password)
            updateRule(ruleLengthText, R.string.pw_rule_length, result.hasMinLength)
            updateRule(ruleUpperText, R.string.pw_rule_upper, result.hasUppercase)
            updateRule(ruleLowerText, R.string.pw_rule_lower, result.hasLowercase)
            updateRule(ruleDigitText, R.string.pw_rule_digit, result.hasDigit)
            updateRule(ruleSpecialText, R.string.pw_rule_special, result.hasSpecialChar)
        }

        refreshPasswordChecklist(passwordInput.text?.toString().orEmpty())

        passwordInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                passwordLayout.error = null
                refreshPasswordChecklist(s?.toString().orEmpty())
            }
        })

        signUpButton.setOnClickListener {
            usernameLayout.error = null
            emailLayout.error = null
            passwordLayout.error = null
            confirmPasswordLayout.error = null

            val username = usernameInput.text?.toString()?.trim().orEmpty()
            val email = emailInput.text?.toString()?.trim().orEmpty()
            val password = passwordInput.text?.toString().orEmpty()
            val confirmPassword = confirmPasswordInput.text?.toString().orEmpty()

            var hasError = false
            if (username.isEmpty()) {
                usernameLayout.error = "Choose a username"
                hasError = true
            }
            if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                emailLayout.error = "Enter a valid email address"
                hasError = true
            }

            val pwResult = PasswordValidator.validate(password)
            val missingMessage = PasswordValidator.missingRequirementsMessage(pwResult)
            if (missingMessage != null) {
                passwordLayout.error = missingMessage
                hasError = true
            }

            if (confirmPassword.isEmpty()) {
                confirmPasswordLayout.error = "Confirm your password"
                hasError = true
            } else if (password != confirmPassword) {
                confirmPasswordLayout.error = "Passwords do not match"
                hasError = true
            }
            if (hasError) return@setOnClickListener

            if (!AuthRepository.isFirebaseConfigured(this)) {
                emailLayout.error = getString(R.string.firebase_missing_error)
                return@setOnClickListener
            }

            signUpButton.isEnabled = false
            signUpButton.text = getString(R.string.action_creating_account)

            AuthRepository.signUp(
                username = username,
                email = email,
                password = password,
                onSuccess = { profile ->
                    getSharedPreferences("LoginPrefs", Context.MODE_PRIVATE)
                        .edit()
                        .putString("Username", profile.username)
                        .putString("Email", profile.email)
                        .putString("Role", profile.role)
                        .putBoolean("isGuest", false)
                        .putBoolean("isLoggedIn", true)
                        .apply()

                    lifecycleScope.launch {
                        QuickBiteRepository(this@SignUpActivity).syncCustomer(
                            username = profile.username,
                            email = profile.email,
                            role = profile.role
                        )
                        QuickToast.show(
                            this@SignUpActivity,
                            "Welcome, ${profile.username}."
                        )
                        startActivity(Intent(this@SignUpActivity, CustomerHubActivity::class.java))
                        finish()
                    }
                },
                onError = { message ->
                    signUpButton.isEnabled = true
                    signUpButton.text = getString(R.string.action_signup)
                    if (message.contains("username", ignoreCase = true)) {
                        usernameLayout.error = message
                    } else {
                        emailLayout.error = message
                    }
                }
            )
        }

        loginRedirectText.setOnClickListener {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }
    }
}
