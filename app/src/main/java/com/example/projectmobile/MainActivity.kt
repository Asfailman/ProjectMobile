package com.example.projectmobile

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Patterns
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.projectmobile.data.QuickBiteRepository
import kotlinx.coroutines.launch
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout

class MainActivity : AppCompatActivity() {

    private lateinit var cooldownManager: LoginCooldownManager
    private lateinit var loginButton: Button
    private lateinit var cooldownText: TextView

    private val handler = Handler(Looper.getMainLooper())
    private val cooldownTicker = object : Runnable {
        override fun run() {
            val remaining = cooldownManager.remainingCooldownSeconds()
            if (remaining > 0) {
                cooldownText.visibility = View.VISIBLE
                cooldownText.text = getString(R.string.cooldown_message, remaining)
                loginButton.isEnabled = false
                loginButton.alpha = 0.55f
                handler.postDelayed(this, 1000L)
            } else {
                cooldownText.visibility = View.GONE
                loginButton.isEnabled = true
                loginButton.alpha = 1f
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeManager.applySavedTheme(this)
        super.onCreate(savedInstanceState)

        val sharedPreferences = getSharedPreferences("LoginPrefs", Context.MODE_PRIVATE)

        val isLoggedIn = sharedPreferences.getBoolean("isLoggedIn", false)
        if (isLoggedIn) {
            val role = sharedPreferences.getString("Role", "Customer")
            val intent = if (role == "Admin") {
                Intent(this, AdminHubActivity::class.java)
            } else {
                Intent(this, CustomerHubActivity::class.java)
            }
            startActivity(intent)
            finish()
            return
        }

        setContentView(R.layout.activity_main)

        cooldownManager = LoginCooldownManager.fromContext(this)

        val usernameLayout = findViewById<TextInputLayout>(R.id.usernameLayout)
        val passwordLayout = findViewById<TextInputLayout>(R.id.passwordLayout)
        val usernameInput = findViewById<TextInputEditText>(R.id.usernameInput)
        val passwordInput = findViewById<TextInputEditText>(R.id.passwordInput)
        val rememberMeCheckbox = findViewById<CheckBox>(R.id.rememberMeCheckbox)
        val guestButton = findViewById<Button>(R.id.guestButton)
        val signUpRedirectText = findViewById<TextView>(R.id.signUpRedirectText)
        val forgotUsernameText = findViewById<TextView>(R.id.forgotUsernameText)
        val forgotPasswordText = findViewById<TextView>(R.id.forgotPasswordText)
        val themeToggleButton = findViewById<ImageButton>(R.id.themeToggleButton)

        loginButton = findViewById(R.id.loginButton)
        cooldownText = findViewById(R.id.cooldownText)

        themeToggleButton.setOnClickListener {
            ThemeManager.toggleTheme(this)
        }

        loginButton.setOnClickListener {
            if (cooldownManager.isLocked()) {
                refreshCooldownUi()
                return@setOnClickListener
            }

            usernameLayout.error = null
            passwordLayout.error = null

            val identifier = usernameInput.text?.toString()?.trim().orEmpty()
            val password = passwordInput.text?.toString().orEmpty()
            val isRememberChecked = rememberMeCheckbox.isChecked

            var hasError = false
            if (identifier.isEmpty()) {
                usernameLayout.error = "Enter your username or email"
                hasError = true
            }
            if (password.isEmpty()) {
                passwordLayout.error = "Enter your password"
                hasError = true
            }
            if (hasError) return@setOnClickListener

            // TODO: remove after promoting an admin role in Firestore
            if (identifier == "admin" && password == "admin123") {
                cooldownManager.recordSuccess()
                sharedPreferences.edit()
                    .putString("Username", "Admin")
                    .putString("Role", "Admin")
                    .putBoolean("isGuest", false)
                    .putBoolean("isLoggedIn", isRememberChecked)
                    .apply()
                startActivity(Intent(this, AdminHubActivity::class.java))
                finish()
                return@setOnClickListener
            }

            if (!AuthRepository.isFirebaseConfigured(this)) {
                passwordLayout.error = getString(R.string.firebase_missing_error)
                return@setOnClickListener
            }

            setSigningIn(true)
            AuthRepository.signIn(
                identifier = identifier,
                password = password,
                onSuccess = { profile ->
                    cooldownManager.recordSuccess()
                    sharedPreferences.edit()
                        .putString("Username", profile.username)
                        .putString("Email", profile.email)
                        .putString("Role", profile.role)
                        .putBoolean("isGuest", false)
                        .putBoolean("isLoggedIn", isRememberChecked)
                        .apply()

                    lifecycleScope.launch {
                        QuickBiteRepository(this@MainActivity).syncCustomer(
                            username = profile.username,
                            email = profile.email,
                            role = profile.role
                        )
                        val destination = if (profile.role == "Admin") {
                            AdminHubActivity::class.java
                        } else {
                            CustomerHubActivity::class.java
                        }
                        startActivity(Intent(this@MainActivity, destination))
                        finish()
                    }
                },
                onError = { message ->
                    setSigningIn(false)
                    val remaining = cooldownManager.recordFailure()
                    if (remaining > 0) {
                        passwordLayout.error = null
                        refreshCooldownUi()
                    } else {
                        passwordLayout.error = message
                    }
                }
            )
        }

        guestButton.setOnClickListener {
            sharedPreferences.edit()
                .putString("Username", "Guest")
                .putString("Role", "Customer")
                .putBoolean("isGuest", true)
                .putBoolean("isLoggedIn", false)
                .apply()
            startActivity(Intent(this, CustomerHubActivity::class.java))
            finish()
        }

        forgotPasswordText.setOnClickListener {
            val prefill = usernameInput.text?.toString()?.trim().orEmpty()
                .takeIf { it.contains("@") }.orEmpty()
            showForgotPasswordDialog(prefill)
        }

        forgotUsernameText.setOnClickListener {
            val prefill = usernameInput.text?.toString()?.trim().orEmpty()
                .takeIf { it.contains("@") }.orEmpty()
            showForgotUsernameDialog(prefill)
        }

        signUpRedirectText.setOnClickListener {
            startActivity(Intent(this, SignUpActivity::class.java))
            finish()
        }

        refreshCooldownUi()
    }

    override fun onResume() {
        super.onResume()
        if (::cooldownManager.isInitialized) {
            refreshCooldownUi()
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(cooldownTicker)
        super.onDestroy()
    }

    private fun refreshCooldownUi() {
        handler.removeCallbacks(cooldownTicker)
        cooldownTicker.run()
    }

    private fun setSigningIn(loading: Boolean) {
        loginButton.isEnabled = !loading && !cooldownManager.isLocked()
        loginButton.text = getString(
            if (loading) R.string.action_signing_in else R.string.action_login
        )
    }

    private fun showForgotPasswordDialog(prefillEmail: String) {
        val view = LayoutInflater.from(this).inflate(R.layout.dialog_email_recovery, null)
        val messageText = view.findViewById<TextView>(R.id.recoveryMessageText)
        val emailLayout = view.findViewById<TextInputLayout>(R.id.recoveryEmailLayout)
        val emailInput = view.findViewById<TextInputEditText>(R.id.recoveryEmailInput)
        val resultText = view.findViewById<TextView>(R.id.recoveryResultText)

        messageText.setText(R.string.forgot_password_message)
        emailInput.setText(prefillEmail)

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.forgot_password_title)
            .setView(view)
            .setPositiveButton(R.string.action_send_reset, null)
            .setNegativeButton(R.string.action_cancel, null)
            .create()

        dialog.setOnShowListener {
            val positive = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            positive.setOnClickListener {
                emailLayout.error = null
                resultText.visibility = View.GONE

                val email = emailInput.text?.toString()?.trim().orEmpty()
                if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                    emailLayout.error = "Enter a valid email address"
                    return@setOnClickListener
                }
                if (!AuthRepository.isFirebaseConfigured(this)) {
                    emailLayout.error = getString(R.string.firebase_missing_error)
                    return@setOnClickListener
                }

                positive.isEnabled = false
                AuthRepository.sendPasswordReset(
                    email = email,
                    onSuccess = {
                        positive.isEnabled = true
                        resultText.visibility = View.VISIBLE
                        resultText.text = getString(R.string.reset_email_sent, email)
                    },
                    onError = { message ->
                        positive.isEnabled = true
                        emailLayout.error = message
                    }
                )
            }
        }
        dialog.show()
    }

    private fun showForgotUsernameDialog(prefillEmail: String) {
        val view = LayoutInflater.from(this).inflate(R.layout.dialog_email_recovery, null)
        val messageText = view.findViewById<TextView>(R.id.recoveryMessageText)
        val emailLayout = view.findViewById<TextInputLayout>(R.id.recoveryEmailLayout)
        val emailInput = view.findViewById<TextInputEditText>(R.id.recoveryEmailInput)
        val resultText = view.findViewById<TextView>(R.id.recoveryResultText)

        messageText.setText(R.string.forgot_username_message)
        emailInput.setText(prefillEmail)

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.forgot_username_title)
            .setView(view)
            .setPositiveButton(R.string.action_find_username, null)
            .setNegativeButton(R.string.action_cancel, null)
            .create()

        dialog.setOnShowListener {
            val positive = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            positive.setOnClickListener {
                emailLayout.error = null
                resultText.visibility = View.GONE

                val email = emailInput.text?.toString()?.trim().orEmpty()
                if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                    emailLayout.error = "Enter a valid email address"
                    return@setOnClickListener
                }
                if (!AuthRepository.isFirebaseConfigured(this)) {
                    emailLayout.error = getString(R.string.firebase_missing_error)
                    return@setOnClickListener
                }

                positive.isEnabled = false
                AuthRepository.lookupUsernameByEmail(
                    email = email,
                    onSuccess = { username ->
                        positive.isEnabled = true
                        resultText.visibility = View.VISIBLE
                        resultText.text = getString(R.string.username_found_message, username)
                    },
                    onError = { message ->
                        positive.isEnabled = true
                        emailLayout.error = message
                    }
                )
            }
        }
        dialog.show()
    }
}
