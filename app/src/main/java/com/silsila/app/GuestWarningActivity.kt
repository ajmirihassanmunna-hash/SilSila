
package com.silsila.app

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.silsila.app.databinding.ActivityGuestWarningBinding

class GuestWarningActivity : AppCompatActivity() {

    private lateinit var binding: ActivityGuestWarningBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityGuestWarningBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Continue as Guest
        binding.continueGuestButton.setOnClickListener {
            val intent = Intent(this, MainActivity::class.java)
            startActivity(intent)
            finish()
        }

        // Back to Login
        binding.backLoginButton.setOnClickListener {
            finish()
        }
    }
}
