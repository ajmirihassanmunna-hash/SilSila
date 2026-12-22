package com.silsila.app

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import androidx.appcompat.app.AppCompatActivity

class CallActivity : AppCompatActivity() {

    private lateinit var callType: String
    private lateinit var contactName: String
    private lateinit var statusText: TextView
    private lateinit var timerText: TextView

    private val handler = Handler(Looper.getMainLooper())
    private var seconds = 0
    private var timerRunning = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        callType = intent.getStringExtra("call_type") ?: "Audio"
        contactName = intent.getStringExtra("contact_name") ?: "SilSila User"

        createCallScreen()
    }

    private fun createCallScreen() {

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(24, 32, 24, 32)
            setBackgroundColor(Color.parseColor("#102B25"))
        }

        val title = TextView(this).apply {
            text = if (callType == "Video") "Video Call" else "Audio Call"
            textSize = 18f
            setTextColor(Color.parseColor("#A8DCC8"))
            gravity = Gravity.CENTER
        }

        val name = TextView(this).apply {
            text = contactName
            textSize = 29f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }

        statusText = TextView(this).apply {
            text = "Connecting..."
            textSize = 15f
            setTextColor(Color.parseColor("#C1D5CC"))
            gravity = Gravity.CENTER
        }

        timerText = TextView(this).apply {
            text = "00:00"
            textSize = 21f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        val muteButton = createButton("Mute")
        val speakerButton = createButton("Speaker")
        val endButton = createButton("End Call")

        muteButton.setOnClickListener {
            muteButton.text =
                if (muteButton.text == "Mute") "Unmute" else "Mute"
        }

        speakerButton.setOnClickListener {
            speakerButton.text =
                if (speakerButton.text == "Speaker") "Earpiece" else "Speaker"
        }

        endButton.setOnClickListener {
            finish()
        }

        controls.addView(muteButton)
        controls.addView(speakerButton)

        if (callType == "Video") {
            val cameraButton = createButton("Camera")
            cameraButton.setOnClickListener {
                cameraButton.text =
                    if (cameraButton.text == "Camera") "Camera Off" else "Camera"
            }
            controls.addView(cameraButton)
        }

        root.addView(title, centeredParams(50))
        root.addView(name, centeredParams(100))
        root.addView(statusText, centeredParams(45))
        root.addView(timerText, centeredParams(55))
        root.addView(controls, centeredParams(70))
        root.addView(endButton, centeredParams(60))

        setContentView(root)
    }

    private fun createButton(label: String): Button {
        return Button(this).apply {
            text = label
            textSize = 12f
            isAllCaps = false
        }
    }

    private fun centeredParams(height: Int): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dp(height)
        ).apply {
            gravity = Gravity.CENTER
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    private val timerRunnable = object : Runnable {
        override fun run() {
            if (!timerRunning) return

            seconds++

            timerText.text = String.format(
                "%02d:%02d",
                seconds / 60,
                seconds % 60
            )

            handler.postDelayed(this, 1000)
        }
    }

    override fun onDestroy() {
        timerRunning = false
        handler.removeCallbacks(timerRunnable)
        super.onDestroy()
    }
}
