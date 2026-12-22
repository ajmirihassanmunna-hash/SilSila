package com.silsila.app

import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import android.graphics.Color
import android.graphics.Typeface
import androidx.appcompat.app.AppCompatActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import com.silsila.app.data.local.SilSilaDatabase
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MessageInfoActivity : AppCompatActivity() {

    private lateinit var database: SilSilaDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        database = SilSilaDatabase.getDatabase(this)

        val messageId = intent.getLongExtra("message_id", -1L)

        createInfoLayout()

        if (messageId == -1L) {
            showError("Message not found")
            return
        }

        CoroutineScope(SupervisorJob() + Dispatchers.Main).launch {
            try {
                val message =
                    database.chatDao().getMessageById(messageId)

                if (message == null) {
                    showError("Message not found")
                } else {
                    showMessageInfo(
                        message.messageText,
                        message.timestamp,
                        message.deliveredAt,
                        message.readAt,
                        message.isEdited
                    )
                }

            } catch (e: Exception) {
                showError("Could not load message information")
            }
        }
    }

    private lateinit var mainLayout: LinearLayout

    private fun createInfoLayout() {

        mainLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(20))
            setBackgroundColor(Color.parseColor("#F3F8F5"))
        }

        val title = TextView(this).apply {
            text = "Message Info"
            textSize = 23f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#173D34"))
            setPadding(0, dp(12), 0, dp(20))
        }

        mainLayout.addView(title)

        setContentView(mainLayout)
    }

    private fun showMessageInfo(
        messageText: String,
        sentAt: Long,
        deliveredAt: Long?,
        readAt: Long?,
        isEdited: Boolean
    ) {

        val messageCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
            setBackgroundColor(Color.WHITE)
        }

        val messageTitle = createText("MESSAGE", 12f, true)
        val messageContent = createText(messageText, 16f, false)

        messageCard.addView(messageTitle)
        messageCard.addView(messageContent)

        mainLayout.addView(messageCard)

        addSectionTitle("Message Status")

        addStatus(
            "✓",
            "Sent",
            formatTime(sentAt)
        )

        addStatus(
            "✓✓",
            "Delivered",
            if (deliveredAt != null) {
                formatTime(deliveredAt)
            } else {
                "Not delivered yet"
            }
        )

        addStatus(
            "✓✓",
            "Read",
            if (readAt != null) {
                formatTime(readAt)
            } else {
                "Not read yet"
            }
        )

        addSectionTitle("Edit Information")

        addStatus(
            "✎",
            "Edited",
            if (isEdited) "Yes" else "No"
        )
    }

    private fun addSectionTitle(text: String) {

        val title = createText(text, 18f, true)
        title.setPadding(0, dp(24), 0, dp(12))

        mainLayout.addView(title)
    }

    private fun addStatus(
        symbol: String,
        title: String,
        subtitle: String
    ) {

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(14), dp(12), dp(14))
            setBackgroundColor(Color.WHITE)
        }

        val icon = createText(symbol, 23f, true)
        icon.setTextColor(Color.parseColor("#16866C"))

        val details = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), 0, 0, 0)
        }

        details.addView(createText(title, 16f, true))
        details.addView(createText(subtitle, 13f, false))

        row.addView(icon)
        row.addView(details)

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )

        params.bottomMargin = dp(5)

        mainLayout.addView(row, params)
    }

    private fun createText(
        value: String,
        size: Float,
        bold: Boolean
    ): TextView {

        return TextView(this).apply {
            text = value
            textSize = size
            setTextColor(Color.parseColor("#173D34"))

            if (bold) {
                typeface = Typeface.DEFAULT_BOLD
            }
        }
    }

    private fun formatTime(timestamp: Long): String {

        val formatter = SimpleDateFormat(
            "dd MMM yyyy, hh:mm a",
            Locale.getDefault()
        )

        return formatter.format(Date(timestamp))
    }

    private fun showError(message: String) {
        mainLayout.addView(
            createText(message, 16f, false)
        )
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
}
