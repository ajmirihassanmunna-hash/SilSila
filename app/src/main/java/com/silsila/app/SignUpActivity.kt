package com.silsila.app

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.silsila.app.databinding.ActivitySignUpBinding
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.auth.FirebaseAuth


class SignUpActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySignUpBinding
    private lateinit var auth: FirebaseAuth

    private var currentLang = "English"

    private var selectedCountryCode = "+91"

    private val languages = arrayOf(
        "English",
        "বাংলা",
        "हिन्दी"
    )

    private val countryList = arrayOf(
        "🇮🇳 India +91",
        "🇧🇩 Bangladesh +880",
        "🇳🇵 Nepal +977",
        "🇺🇸 USA +1",
        "🇬🇧 UK +44"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivitySignUpBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()

        // Country Code
        binding.countryButton.text = "🇮🇳 +91"

        binding.countryButton.setOnClickListener {
            showCountryPicker()
        }

        // আগে থেকে Email Verified Account থাকলে MainActivity
        val currentUser = auth.currentUser

        if (currentUser != null) {

            currentUser.reload().addOnCompleteListener {

                val user = auth.currentUser

                if (user != null && user.isEmailVerified) {
                    goToMain()
                }
            }
        }

        // Language Selection
        binding.languageButton.setOnClickListener {

            AlertDialog.Builder(this)
                .setTitle("Select Language / ভাষা বাছো")
                .setItems(languages) { _, which ->

                    currentLang = when (which) {
                        1 -> "Bangla"
                        2 -> "Hindi"
                        else -> "English"
                    }

                    binding.languageButton.text = languages[which]

                    updateLanguage()
                }
                .show()
        }

        // Create Account
        binding.signupButton.setOnClickListener {
            createAccount()
        }

        // Login
        binding.loginButton.setOnClickListener {
        startActivity(Intent(this, LoginActivity::class.java))
        }
    }

    // Country Code Selection
    private fun showCountryPicker() {

        AlertDialog.Builder(this)
            .setTitle("Select Country Code")
            .setItems(countryList) { _, which ->

                selectedCountryCode = when (which) {
                    0 -> "+91"
                    1 -> "+880"
                    2 -> "+977"
                    3 -> "+1"
                    4 -> "+44"
                    else -> "+91"
                }

                binding.countryButton.text = when (which) {
                    0 -> "🇮🇳 +91"
                    1 -> "🇧🇩 +880"
                    2 -> "🇳🇵 +977"
                    3 -> "🇺🇸 +1"
                    4 -> "🇬🇧 +44"
                    else -> "🇮🇳 +91"
                }
            }
            .show()
    }

    // Create Email Account
    private fun createAccount() {
        val mobile = binding.phoneInput.text.toString().trim()
        val name = binding.nameInput.text.toString().trim()
        if (mobile.isEmpty()) {
    showMessage("Mobile Number লিখো")
    return
}
        if (!mobile.matches(Regex("^[0-9]{7,15}$"))) {
    showMessage("সঠিক Mobile Number লিখো")
    return
}

        val email = binding.emailInput.text.toString()
            .trim()
            .lowercase()

        val password = binding.passwordInput.text.toString()

        if (name.isEmpty()) {
            showMessage("তোমার নাম লিখো")
            return
        }
    val fullMobileNumber = selectedCountryCode + mobile

        if (!android.util.Patterns.EMAIL_ADDRESS
                .matcher(email).matches()) {

            showMessage("সঠিক Email Address দাও")
            return
        }

        if (password.length < 6) {
            showMessage("Password কমপক্ষে ৬ অক্ষরের হতে হবে")
            return
        }

        binding.signupButton.isEnabled = false

        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->

                if (task.isSuccessful) {

                    val user = task.result?.user

                    if (user == null) {
                        binding.signupButton.isEnabled = true
                        showMessage("Account তৈরি করা যায়নি")
                        return@addOnCompleteListener
                    }

                    val profileUpdates =
                        UserProfileChangeRequest.Builder()
                            .setDisplayName(name)
                            .build()
                    
                    user.updateProfile(profileUpdates)
    .addOnCompleteListener { profileTask ->

        if (profileTask.isSuccessful) {

            // Send Email Verification
            sendVerificationEmail(user, name)

        } else {

            binding.signupButton.isEnabled = true

            showMessage(
                "Profile Update Failed: ${
                    profileTask.exception?.localizedMessage
                }"
            )
        }
    }


                } else {

                    binding.signupButton.isEnabled = true

                    showMessage(
                        "Signup Failed: ${task.exception?.localizedMessage}"
                    )
                }
            }
    }

    // Send Email Verification Link
    private fun sendVerificationEmail(
        user: FirebaseUser,
        name: String
    ) {

        user.sendEmailVerification()
            .addOnCompleteListener { emailTask ->

                binding.signupButton.isEnabled = true

                if (emailTask.isSuccessful) {

                    getSharedPreferences(
                        "SilSilaPrefs",
                        MODE_PRIVATE
                    ).edit()
                        .putString("userName", name)
                        .putString("userEmail", user.email)
                        .apply()

                    showMessage(
                        "Account তৈরি হয়েছে!\n" +
                        "তোমার Email খুলে Verification Link-এ ক্লিক করো।"
                    )

                } else {

                    showMessage(
                        "Account তৈরি হয়েছে, কিন্তু Verification Email পাঠানো যায়নি: " +
                        "${emailTask.exception?.localizedMessage}"
                    )
                }
            }
    }

    
// Email Login
private fun loginAccount() {

    val email = binding.emailInput.text.toString()
        .trim()
        .lowercase()

    val password = binding.passwordInput.text.toString()

    if (email.isEmpty() || password.isEmpty()) {
        showMessage("Email ও Password দাও")
        return
    }

    binding.loginButton.isEnabled = false

    auth.signInWithEmailAndPassword(email, password)
        .addOnCompleteListener { task ->

            if (task.isSuccessful) {

                val user = task.result?.user

                if (user == null) {
                    binding.loginButton.isEnabled = true
                    showMessage("Account পাওয়া যায়নি")
                    return@addOnCompleteListener
                }

                // Reload User Information
                user.reload()
                    .addOnCompleteListener reloadListener@{ reloadTask ->

                        if (!reloadTask.isSuccessful) {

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

                        // Check Email Verification
                        if (updatedUser.isEmailVerified) {

                            goToMain()

                        } else {

                            // Resend Verification Email
                            updatedUser.sendEmailVerification()
                                .addOnCompleteListener verificationListener@{ emailTask ->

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
                    "Login Failed: " +
                    "${task.exception?.localizedMessage}"
                )
            }
        }
}

// Language Update
private fun updateLanguage() {

    when (currentLang) {

        "Bangla" -> {

            binding.createAccountTitle.text =
                "তোমার অ্যাকাউন্ট বানাও"

            binding.signupButton.text =
                "অ্যাকাউন্ট বানাও"

            binding.loginButton.text =
                "লগইন"
        }

        "Hindi" -> {

            binding.createAccountTitle.text =
                "Apna Account Banayein"

            binding.signupButton.text =
                "Account Banayein"

            binding.loginButton.text =
                "Login"
        }

        else -> {

            binding.createAccountTitle.text =
                "Create your account"

            binding.signupButton.text =
                "Create Account"

            binding.loginButton.text =
                "Login"
        }
    }
}

// Show Message
private fun showMessage(message: String) {

    Toast.makeText(
        this,
        message,
        Toast.LENGTH_LONG
    ).show()
}

// Open MainActivity
private fun goToMain() {

    startActivity(
        Intent(this, MainActivity::class.java)
    )

    finish()
}
}