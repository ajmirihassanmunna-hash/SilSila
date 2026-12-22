package com.silsila.app

import android.content.Intent
import android.os.Bundle
import android.text.method.PasswordTransformationMethod
import android.text.method.HideReturnsTransformationMethod
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.silsila.app.databinding.ActivityLoginBinding

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var auth: FirebaseAuth

    private var isPasswordVisible = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        // Check Existing Firebase Session
        val currentUser = FirebaseAuth.getInstance().currentUser

        if (currentUser != null) {
            currentUser.reload().addOnCompleteListener { task ->

        val updatedUser = FirebaseAuth.getInstance().currentUser

        if (task.isSuccessful &&
            updatedUser != null &&
            updatedUser.isEmailVerified
        ) {
            goToMain()
        } else {
            FirebaseAuth.getInstance().signOut()
        }
    }
}

        // Firebase Authentication
        auth = FirebaseAuth.getInstance()

        // Password Show / Hide
        binding.passwordInput.setOnClickListener {
            togglePasswordVisibility()
        }

        // Login Button
        binding.loginButton.setOnClickListener {
            loginAccount()
        }

        // Forgot Password
        binding.forgotPasswordButton.setOnClickListener {
            showMessage("Password Recovery পরবর্তী ধাপে যুক্ত হবে")
        }

        // Create New Account
        binding.signupButton.setOnClickListener {
            startActivity(
                Intent(this, SignUpActivity::class.java)
            )
        }
    }

    private fun togglePasswordVisibility() {

        val cursorPosition = binding.passwordInput.selectionEnd

        isPasswordVisible = !isPasswordVisible

        binding.passwordInput.transformationMethod =
            if (isPasswordVisible) {
                HideReturnsTransformationMethod.getInstance()
            } else {
                PasswordTransformationMethod.getInstance()
            }

        binding.passwordInput.setSelection(
            cursorPosition.coerceAtLeast(0)
        )
    }

    // Firebase Email Login
    private fun loginAccount() {

        val email = binding.loginIdInput.text.toString()
            .trim()
            .lowercase()

        val password = binding.passwordInput.text.toString()

        if (email.isEmpty()) {
            showMessage("Email Address লিখো")
            return
        }

        if (password.isEmpty()) {
            showMessage("Password লিখো")
            return
        }

        binding.loginButton.isEnabled = false

        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->

                if (task.isSuccessful) {

                    val user = auth.currentUser

                    if (user == null) {
                        binding.loginButton.isEnabled = true
                        showMessage("Account পাওয়া যায়নি")
                        return@addOnCompleteListener
                    }

                    // Refresh Email Verification Status
                    user.reload()
                        .addOnCompleteListener reloadListener@{ reloadTask ->

                            if (!reloadTask.isSuccessful) {
                                auth.signOut()
                                binding.loginButton.isEnabled = true

                                showMessage(
                                    "Account Status Update Failed: " +
                                    "${reloadTask.exception?.localizedMessage}"
                                )

                                return@reloadListener
                            }

                            val updatedUser = auth.currentUser

                            if (updatedUser == null) {
                                binding.loginButton.isEnabled = true
                                showMessage("Account পাওয়া যায়নি")
                                return@reloadListener
                            }

                            if (updatedUser.isEmailVerified) {

                                goToMain()

                            } else {

                                updatedUser.sendEmailVerification()
                                    .addOnCompleteListener { emailTask ->

                                        auth.signOut()
                                        binding.loginButton.isEnabled = true

                                        if (emailTask.isSuccessful) {
                                            showMessage(
                                                "তোমার Email এখনো Verify হয়নি। " +
                                                "নতুন Verification Link পাঠানো হয়েছে। " +
                                                "Email Verify করে আবার Login করো।"
                                            )
                                        } else {
                                            showMessage(
                                                "Verification Link পাঠানো যায়নি: " +
                                                "${emailTask.exception?.localizedMessage}"
                                            )
                                        }
                                    }
                            }
                        }

                } else {

                    binding.loginButton.isEnabled = true

                    showMessage(
                        "Login Failed: ${task.exception?.localizedMessage}"
                    )
                }
            }
    }

    // Show Message
    private fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    // Open MainActivity
    private fun goToMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
