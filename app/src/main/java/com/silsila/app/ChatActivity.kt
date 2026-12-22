package com.silsila.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.silsila.app.data.local.MessageEntity
import com.silsila.app.data.local.SilSilaDatabase
import com.silsila.app.databinding.ActivityChatBinding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import android.view.MotionEvent
import android.content.Intent

class ChatActivity : AppCompatActivity() {

    private lateinit var binding: ActivityChatBinding
    private lateinit var database: SilSilaDatabase
    private lateinit var chatId: String

    private var selectedReplyMessageId: Long? = null
    private var selectedReplyText: String? = null
    // Multiple message selection
private val selectedMessageIds = linkedSetOf<Long>()

private val messageBubbleViews =
    mutableMapOf<Long, LinearLayout>()
    
    private val messageSelectionMarks = mutableMapOf<Long, TextView>()

    private val activityScope =
        CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityChatBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->

    val bars = insets.getInsets(
        WindowInsetsCompat.Type.systemBars() or
            WindowInsetsCompat.Type.displayCutout()
    )

    val ime = insets.getInsets(
        WindowInsetsCompat.Type.ime()
    )

    val bottomInset = maxOf(bars.bottom, ime.bottom)

    view.setPadding(
        bars.left,
        bars.top,
        bars.right,
        bottomInset
    )

    insets
}

        val name = intent.getStringExtra("contact_name") ?: "SilSila User"

        chatId = name

        binding.contactName.text = name
        binding.contactStatus.text = "Demo Chat"

        database = SilSilaDatabase.getDatabase(this)

        binding.backButton.setOnClickListener {
            finish()
        }
        
        // Audio Call Button
binding.audioCallButton.setOnClickListener {

    val intent = Intent(this, CallActivity::class.java).apply {
        putExtra("contact_name", name)
        putExtra("call_type", "Audio")
    }

    startActivity(intent)
}

// Video Call Button
binding.videoCallButton.setOnClickListener {

    val intent = Intent(this, CallActivity::class.java).apply {
        putExtra("contact_name", name)
        putExtra("call_type", "Video")
    }

    startActivity(intent)
}

        binding.sendButton.setOnClickListener {
            sendMessage()
        }

        binding.messageInput.setOnEditorActionListener { _, _, _ ->
            sendMessage()
            true
        }

        binding.demoReceiveButton.setOnClickListener {
            receiveDemoMessage()
        }

                binding.cancelReplyButton.setOnClickListener {
            cancelReply()
        }

        // Close message selection
        binding.selectionCloseButton.setOnClickListener {
            clearMessageSelection()
        }

        
        // Open selected message options
binding.selectionMoreButton.setOnClickListener {

    if (selectedMessageIds.isNotEmpty()) {

        activityScope.launch {

            val allMessages = database.chatDao()
                .getMessages(chatId)
                .first()

            val selectedMessage = if (selectedMessageIds.size == 1) {
                allMessages.firstOrNull {
                    it.id == selectedMessageIds.first()
                }
            } else {
                null
            }

            val popupMenu = PopupMenu(
                this@ChatActivity,
                binding.selectionMoreButton
            )

            popupMenu.menu.add("Reply")

            // Only own single message can be edited or viewed
            if (selectedMessage?.isSentByMe == true) {
                popupMenu.menu.add("Edit")
                popupMenu.menu.add("Info")
            }

            popupMenu.menu.add("Copy")
            popupMenu.menu.add("Forward")
            popupMenu.menu.add("Delete")

            popupMenu.setOnMenuItemClickListener { item ->

                when (item.title.toString()) {

                    "Reply" -> {

                        if (selectedMessageIds.size != 1) {

                            Toast.makeText(
                                this@ChatActivity,
                                "Select only one message to reply",
                                Toast.LENGTH_SHORT
                            ).show()

                        } else if (selectedMessage != null) {

                            clearMessageSelection()

                            startReply(
                                selectedMessage.id,
                                selectedMessage.messageText
                            )
                        }

                        true
                    }

                    "Edit" -> {

                        if (selectedMessage?.isSentByMe == true) {

                            val editText = android.widget.EditText(
                                this@ChatActivity
                            ).apply {
                                setText(selectedMessage.messageText)
                                setSelection(text.length)
                            }

                            AlertDialog.Builder(this@ChatActivity)
                                .setTitle("Edit Message")
                                .setView(editText)
                                .setNegativeButton("Cancel", null)
                                .setPositiveButton("Save") { _, _ ->

                                    val newText = editText.text
                                        .toString()
                                        .trim()

                                    if (newText.isNotEmpty()) {

                                        activityScope.launch {

                                            database.chatDao().updateMessage(
                                                selectedMessage.id,
                                                newText
                                            )

                                            clearMessageSelection()
                                        }
                                    }
                                }
                                .show()
                        }

                        true
                    }

                    "Info" -> {

                        if (selectedMessage?.isSentByMe == true) {

                            val intent = android.content.Intent(
                                this@ChatActivity,
                                MessageInfoActivity::class.java
                            )

                            intent.putExtra(
                                "message_id",
                                selectedMessage.id
                            )

                            clearMessageSelection()
                            startActivity(intent)
                        }

                        true
                    }

                    "Copy" -> {

                        val selectedMessages = allMessages
                            .filter {
                                selectedMessageIds.contains(it.id)
                            }
                            .sortedBy { it.timestamp }

                        if (selectedMessages.isNotEmpty()) {

                            val copiedText =
                                selectedMessages.joinToString("\n") {
                                    it.messageText
                                }

                            val clipboard =
                                getSystemService(
                                    Context.CLIPBOARD_SERVICE
                                ) as ClipboardManager

                            val clip = ClipData.newPlainText(
                                "SilSila Messages",
                                copiedText
                            )

                            clipboard.setPrimaryClip(clip)

                            Toast.makeText(
                                this@ChatActivity,
                                "${selectedMessages.size} messages copied",
                                Toast.LENGTH_SHORT
                            ).show()

                            clearMessageSelection()
                        }

                        true
                    }

                    "Forward" -> {
                        forwardSelectedMessages()
                        true
                    }

                    "Delete" -> {

                        val idsToDelete = selectedMessageIds.toList()

                        AlertDialog.Builder(this@ChatActivity)
                            .setTitle("Delete Messages")
                            .setMessage(
                                "Are you sure you want to delete ${idsToDelete.size} selected message(s)?"
                            )
                            .setNegativeButton("Cancel", null)
                            .setPositiveButton("Delete") { _, _ ->

                                activityScope.launch {

                                    idsToDelete.forEach { messageId ->
                                        database.chatDao()
                                            .deleteMessage(messageId)
                                    }

                                    clearMessageSelection()

                                    Toast.makeText(
                                        this@ChatActivity,
                                        "Messages deleted",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                            .show()

                        true
                    }

                    else -> false
                }
            }

            popupMenu.show()
        }
    }
}

        loadMessages()
    }

                        private fun loadMessages() {
    activityScope.launch {
        database.chatDao().markMessagesAsRead(chatId)

        database.chatDao().getMessages(chatId).collect { messages ->
            binding.messagesContainer.removeAllViews()
            messageBubbleViews.clear()
            messageSelectionMarks.clear()

            var previousDateKey: String? = null
            val messageMap = messages.associateBy { it.id }

            messages.forEach { message ->
                val currentDateKey = getDateKey(message.timestamp)

                if (currentDateKey != previousDateKey) {
                    addDateSeparator(message.timestamp)
                    previousDateKey = currentDateKey
                }

                val originalMessage = message.replyToMessageId?.let {
                    messageMap[it]
                }

                addMessage(
                    message.id,
                    message.messageText,
                    message.isSentByMe,
                    message.timestamp,
                    message.isRead,
                    originalMessage,
                    message.isForwarded,
                    message.originalSenderName,
                    message.senderName,
                    message.replyToMessageId
                )
            }

            updateSelectionToolbar()
            scrollToBottom()
        }
    }
}

    private fun getDateKey(timestamp: Long): String {

        val dateFormat = SimpleDateFormat(
            "yyyyMMdd",
            Locale.getDefault()
        )

        return dateFormat.format(Date(timestamp))
    }

    private fun getDateLabel(timestamp: Long): String {

        val messageDate = getDateKey(timestamp)

        val today = Calendar.getInstance()
        val todayKey = getDateKey(today.timeInMillis)

        val yesterday = Calendar.getInstance()
        yesterday.add(Calendar.DAY_OF_YEAR, -1)

        val yesterdayKey = getDateKey(yesterday.timeInMillis)

        return when (messageDate) {

            todayKey -> "Today"

            yesterdayKey -> "Yesterday"

            else -> SimpleDateFormat(
                "dd MMMM yyyy",
                Locale.getDefault()
            ).format(Date(timestamp))
        }
    }

    // Date separator
    private fun addDateSeparator(timestamp: Long) {

        val dateView = TextView(this).apply {

            text = getDateLabel(timestamp)
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD

            setTextColor(Color.parseColor("#53665E"))

            gravity = Gravity.CENTER

            setPadding(
                dp(14),
                dp(6),
                dp(14),
                dp(6)
            )

            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(20).toFloat()
                setColor(Color.parseColor("#E4EBE7"))
            }
        }

        val params = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {

            gravity = Gravity.CENTER
            topMargin = dp(12)
            bottomMargin = dp(12)
        }

        binding.messagesContainer.addView(dateView, params)
    }
    
        // Send message
    private fun sendMessage() {

        val message = binding.messageInput.text.toString().trim()

        if (message.isEmpty()) {
            Toast.makeText(
                this,
                "Write a message first",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val replyId = selectedReplyMessageId

        activityScope.launch {

            try {

                database.chatDao().insertMessage(
                    MessageEntity(
                        chatId = chatId,
                        senderName = "You",
                        messageText = message,
                        isSentByMe = true,
                        isRead = true,
                        replyToMessageId = replyId,
                        timestamp = System.currentTimeMillis()
                    )
                )
                
                val savedMessage = database.chatDao()
    .getMessages(chatId)
    .first()
    .lastOrNull()

Toast.makeText(
    this@ChatActivity,
    "Saved characters: ${savedMessage?.messageText?.length ?: 0}",
    Toast.LENGTH_LONG
).show()

                binding.messageInput.text.clear()
                cancelReply()

            } catch (e: Exception) {

                Toast.makeText(
                    this@ChatActivity,
                    "Message could not be saved",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    // Demo incoming message
    private fun receiveDemoMessage() {

        val demoMessages = listOf(
            "Hello! How are you?",
            "I will call you later.",
            "Thank you!",
            "Where are you now?",
            "Are you available?"
        )

        val incomingMessage = demoMessages.random()

        activityScope.launch {

            try {

                database.chatDao().insertMessage(
                    MessageEntity(
                        chatId = chatId,
                        senderName = chatId,
                        messageText = incomingMessage,
                        isSentByMe = false,
                        isRead = false,
                        timestamp = System.currentTimeMillis()
                    )
                )

                Toast.makeText(
                    this@ChatActivity,
                    "Demo message received",
                    Toast.LENGTH_SHORT
                ).show()

            } catch (e: Exception) {

                Toast.makeText(
                    this@ChatActivity,
                    "Could not receive demo message",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    // Start Reply
    private fun startReply(
        messageId: Long,
        message: String
    ) {

        selectedReplyMessageId = messageId
        selectedReplyText = message

        binding.replyPreviewText.text = message
        binding.replyPreviewContainer.visibility = View.VISIBLE

        binding.messageInput.requestFocus()
    }

    // Cancel Reply
    private fun cancelReply() {

        selectedReplyMessageId = null
        selectedReplyText = null

        binding.replyPreviewContainer.visibility = View.GONE
    }

    // Display message bubble
    private fun addMessage(
        messageId: Long,
        message: String,
        isSentByMe: Boolean,
        timestamp: Long,
        isRead: Boolean,
        originalMessage: MessageEntity?,
        isForwarded: Boolean,
        originalSenderName: String?,
        senderName: String,
        replyToMessageId: Long?
    ) {

        val bubbleContainer = LinearLayout(this).apply {

            orientation = LinearLayout.VERTICAL

            setPadding(
                dp(13),
                dp(9),
                dp(13),
                dp(6)
            )

            background = GradientDrawable().apply {

                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(14).toFloat()

                setColor(
                    if (isSentByMe) {
                        Color.parseColor("#D9F5E9")
                    } else {
                        Color.WHITE
                    }
                )
            }
        }
        
        // Message Selection Tick Mark
val selectionMark = TextView(this).apply {

    text = "✓"
    textSize = 14f
    typeface = Typeface.DEFAULT_BOLD

    gravity = Gravity.CENTER
    setTextColor(Color.WHITE)

    background = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(Color.parseColor("#16866C"))
    }

    visibility = View.GONE
}

val selectionMarkParams = LinearLayout.LayoutParams(
    dp(24),
    dp(24)
).apply {
    gravity = Gravity.END
    bottomMargin = dp(4)
}

bubbleContainer.addView(selectionMark, selectionMarkParams)

messageSelectionMarks[messageId] = selectionMark

        // Forwarded information
        if (isForwarded) {

            val forwardedLabel = TextView(this).apply {

                text = "↪ Forwarded from ${
    originalSenderName?.takeIf { it.isNotBlank() } ?: senderName
}"

                textSize = 11f
                typeface = Typeface.DEFAULT_BOLD

                setTextColor(Color.parseColor("#16866C"))

                setPadding(0, 0, 0, dp(6))
            }

            bubbleContainer.addView(forwardedLabel)
        }

        // Reply preview
        if (originalMessage != null) {

            val replyBox = LinearLayout(this).apply {

                orientation = LinearLayout.VERTICAL

                setPadding(
                    dp(9),
                    dp(6),
                    dp(9),
                    dp(6)
                )

                background = GradientDrawable().apply {

                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(7).toFloat()

                    setColor(Color.parseColor("#C5E5D8"))
                }
            }

            val replySender = TextView(this).apply {

                text = originalMessage.senderName
                textSize = 11f
                typeface = Typeface.DEFAULT_BOLD

                setTextColor(Color.parseColor("#16866C"))
            }

            val replyText = TextView(this).apply {

                text = originalMessage.messageText
                textSize = 13f
                maxLines = 2

                setTextColor(Color.parseColor("#53665E"))
            }

            replyBox.addView(replySender)
            replyBox.addView(replyText)

            val replyParams = LinearLayout.LayoutParams(
    ViewGroup.LayoutParams.MATCH_PARENT,
    ViewGroup.LayoutParams.WRAP_CONTENT
).apply {
    bottomMargin = dp(7)
}

bubbleContainer.addView(replyBox, replyParams)
}

// Message Text
val messageView = TextView(this).apply {

    text = message
    textSize = 15f

    setTextColor(Color.parseColor("#173D34"))

    layoutParams = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.WRAP_CONTENT,
        ViewGroup.LayoutParams.WRAP_CONTENT
    )

    setMaxWidth(
        (resources.displayMetrics.widthPixels * 0.70f).toInt() - dp(26)
    )

    setSingleLine(false)
    setHorizontallyScrolling(false)

    maxLines = Int.MAX_VALUE
    ellipsize = null

    breakStrategy = android.text.Layout.BREAK_STRATEGY_SIMPLE

    gravity = Gravity.START
}

bubbleContainer.addView(messageView)
// Message Selection
messageBubbleViews[messageId] = bubbleContainer

selectionMark.visibility =
    if (selectedMessageIds.contains(messageId)) {
        View.VISIBLE
    } else {
        View.GONE
    }

// Message Swipe and 3-second Long Press Gesture

val gestureHandler = android.os.Handler(
    android.os.Looper.getMainLooper()
)

var startX = 0f
var startY = 0f
var isLongPressed = false
var hasMoved = false

val longPressRunnable = Runnable {

    if (!hasMoved && selectedMessageIds.isEmpty()) {

        isLongPressed = true
        toggleMessageSelection(messageId)
    }
}

bubbleContainer.setOnTouchListener { view, event ->

    when (event.action) {

        android.view.MotionEvent.ACTION_DOWN -> {

            startX = event.x
            startY = event.y

            isLongPressed = false
            hasMoved = false

            gestureHandler.postDelayed(
                longPressRunnable,
                3000
            )

            true
        }

        android.view.MotionEvent.ACTION_MOVE -> {

            val diffX = event.x - startX
            val diffY = event.y - startY

            if (
                kotlin.math.abs(diffX) > dp(12) ||
                kotlin.math.abs(diffY) > dp(12)
            ) {
                hasMoved = true
                gestureHandler.removeCallbacks(
                    longPressRunnable
                )
            }

            true
        }

                android.view.MotionEvent.ACTION_UP -> {

            gestureHandler.removeCallbacks(longPressRunnable)

            if (isLongPressed) {
                return@setOnTouchListener true
            }

            val diffX = event.x - startX
            val diffY = event.y - startY

            // Selection Mode: tap to select or deselect
            if (selectedMessageIds.isNotEmpty()) {

                if (!hasMoved) {
                    toggleMessageSelection(messageId)
                }

                return@setOnTouchListener true
            }

            // Swipe Gesture
            if (
                kotlin.math.abs(diffX) > dp(50) &&
                kotlin.math.abs(diffX) > kotlin.math.abs(diffY)
            ) {

                if (diffX > 0) {

                    // Right Swipe: Reply only for incoming messages
                    if (!isSentByMe) {
                        startReply(messageId, message)
                    }

                } else {

                    // Left Swipe: Forward
                    selectedMessageIds.clear()
                    selectedMessageIds.add(messageId)

                    forwardSelectedMessages()
                }
            }

            true
        }

        android.view.MotionEvent.ACTION_CANCEL -> {

            gestureHandler.removeCallbacks(longPressRunnable)
            true
        }

        else -> true
    }
}



        // Footer
        val footer = LinearLayout(this).apply {

            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
        }

        val timeFormat = SimpleDateFormat(
            "hh:mm a",
            Locale.getDefault()
        )

        val timeView = TextView(this).apply {

            text = timeFormat.format(Date(timestamp))
            textSize = 10f

            setTextColor(Color.parseColor("#82918B"))
        }

        footer.addView(timeView)

        if (isSentByMe) {

            val statusView = TextView(this).apply {

                text = if (isRead) "  ✓✓" else "  ✓"
                textSize = 12f
                typeface = Typeface.DEFAULT_BOLD

                setTextColor(Color.parseColor("#16866C"))
            }

            footer.addView(statusView)
        }

        val footerParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = dp(4)
        }

        bubbleContainer.addView(footer, footerParams)

        val bubbleParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {

            gravity = if (isSentByMe) Gravity.END else Gravity.START
            bottomMargin = dp(9)

            if (isSentByMe) {
                marginStart = dp(45)
            } else {
                marginEnd = dp(45)
            }
        }

        binding.messagesContainer.addView(
            bubbleContainer,
            bubbleParams
        )
    }
    
    // Select or deselect message
private fun toggleMessageSelection(messageId: Long) {

    if (selectedMessageIds.contains(messageId)) {
        selectedMessageIds.remove(messageId)
    } else {
        selectedMessageIds.add(messageId)
    }

    messageSelectionMarks[messageId]?.visibility =
        if (selectedMessageIds.contains(messageId)) {
            View.VISIBLE
        } else {
            View.GONE
        }

    updateSelectionToolbar()
}

// Update selection toolbar
private fun updateSelectionToolbar() {

    val count = selectedMessageIds.size

    if (count > 0) {

        binding.selectionToolbar.visibility = View.VISIBLE
        binding.selectionCount.text = "$count Selected"

    } else {

        binding.selectionToolbar.visibility = View.GONE
    }
}

// Clear selection
private fun clearMessageSelection() {

    selectedMessageIds.clear()

    messageSelectionMarks.values.forEach { mark ->
        mark.visibility = View.GONE
    }

    updateSelectionToolbar()
}
    
        // Message options
    private fun showMessageOptions(
        message: MessageEntity,
        anchorView: View
    ) {

        val popupMenu = PopupMenu(this, anchorView)

        popupMenu.menu.add("Reply")
        popupMenu.menu.add("Copy")
        popupMenu.menu.add("Forward")
        popupMenu.menu.add("Delete")

        popupMenu.setOnMenuItemClickListener { item ->

            when (item.title.toString()) {

                "Reply" -> {
                    startReply(message.id, message.messageText)
                    true
                }

                "Copy" -> {

                    val clipboard =
                        getSystemService(Context.CLIPBOARD_SERVICE)
                            as ClipboardManager

                    val clip = ClipData.newPlainText(
                        "SilSila Message",
                        message.messageText
                    )

                    clipboard.setPrimaryClip(clip)

                    Toast.makeText(
                        this,
                        "Message copied",
                        Toast.LENGTH_SHORT
                    ).show()

                    true
                }

                "Forward" -> {
    forwardSelectedMessages()
    true
}

                "Delete" -> {

    AlertDialog.Builder(this@ChatActivity)
        .setTitle("Delete message?")
        .setMessage(
            "Are you sure you want to delete this message? This action cannot be undone."
        )
        .setNegativeButton("Cancel") { dialog, _ ->
            dialog.dismiss()
        }
        .setPositiveButton("Delete") { dialog, _ ->

            activityScope.launch {
                try {
                    database.chatDao().deleteMessage(message.id)

                    Toast.makeText(
                        this@ChatActivity,
                        "Message deleted from this device",
                        Toast.LENGTH_SHORT
                    ).show()

                } catch (e: Exception) {
                    Toast.makeText(
                        this@ChatActivity,
                        "Could not delete message",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
        .show()

    true
}

                else -> false
            }
        }

        popupMenu.show()
    }

    
        // Forward multiple selected messages
private fun forwardSelectedMessages() {

    val selectedIds = selectedMessageIds.toSet()

    if (selectedIds.isEmpty()) {
        return
    }

    activityScope.launch {

        try {

            val allMessages =
                database.chatDao().getMessages(chatId).first()

            val messagesToForward = allMessages.filter {
                selectedIds.contains(it.id)
            }.sortedBy { it.timestamp }

            if (messagesToForward.isEmpty()) {
                Toast.makeText(
                    this@ChatActivity,
                    "No messages selected",
                    Toast.LENGTH_SHORT
                ).show()
                return@launch
            }

            val existingChats =
                database.chatDao().getAllChatIds().first()

            val allChats = (
                existingChats + listOf(
                    "Rahim",
                    "Karim",
                    "Salma",
                    "SilSila User"
                )
            ).distinct().filter { it != chatId }

            if (allChats.isEmpty()) {
                Toast.makeText(
                    this@ChatActivity,
                    "No other chats available",
                    Toast.LENGTH_SHORT
                ).show()
                return@launch
            }

            val selectedChats = BooleanArray(allChats.size)

            AlertDialog.Builder(this@ChatActivity)
                .setTitle("Forward ${messagesToForward.size} message(s)")
                .setMultiChoiceItems(
                    allChats.toTypedArray(),
                    selectedChats
                ) { _, which, isChecked ->
                    selectedChats[which] = isChecked
                }
                .setPositiveButton("Forward") { _, _ ->

                    val targets = allChats.filterIndexed {
                        index, _ -> selectedChats[index]
                    }

                    if (targets.isEmpty()) {
                        Toast.makeText(
                            this@ChatActivity,
                            "Select at least one chat",
                            Toast.LENGTH_SHORT
                        ).show()
                        return@setPositiveButton
                    }

                    activityScope.launch {

                        try {

                            targets.forEach { targetChat ->

                                messagesToForward.forEach { message ->

                                    val originalSender = when {
                                        message.isForwarded &&
                                            !message.originalSenderName.isNullOrBlank() ->
                                            message.originalSenderName

                                        message.isSentByMe ->
                                            "You"

                                        else ->
                                            message.senderName
                                    }

                                    database.chatDao().insertMessage(
                                        MessageEntity(
                                            chatId = targetChat,
                                            senderName = "You",
                                            messageText = message.messageText,
                                            isSentByMe = true,
                                            isRead = true,
                                            isForwarded = true,
                                            originalSenderName = originalSender,
                                            timestamp = System.currentTimeMillis()
                                        )
                                    )
                                }
                            }

                            clearMessageSelection()

                            Toast.makeText(
                                this@ChatActivity,
                                "${messagesToForward.size} messages forwarded to ${targets.size} chat(s)",
                                Toast.LENGTH_LONG
                            ).show()

                        } catch (e: Exception) {

                            Toast.makeText(
                                this@ChatActivity,
                                "Could not forward messages",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
                .setNegativeButton("Cancel", null)
                .show()

        } catch (e: Exception) {

            Toast.makeText(
                this@ChatActivity,
                "Could not load messages or chats",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
}

    // Convert dp to pixels
    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    // Scroll to latest message
    private fun scrollToBottom() {

        binding.messagesContainer.post {

            val parent = binding.messagesContainer.parent

            if (parent is android.widget.ScrollView) {
                parent.fullScroll(View.FOCUS_DOWN)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        activityScope.cancel()
    }
   } 