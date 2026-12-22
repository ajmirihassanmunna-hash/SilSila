package com.silsila.app

import android.widget.ImageView
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.silsila.app.data.local.SilSilaDatabase
import com.silsila.app.databinding.ActivityMainBinding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import android.text.Editable
import android.text.TextWatcher

data class ChatItem(
    val name: String,
    val lastMessage: String,
    val time: String,
    var unreadCount: Int
)

data class CallItem(
    val name: String,
    val callType: String,
    val callMode: String,
    val time: String,
    val isViewed: Boolean = false
)

class MainActivity : AppCompatActivity() {

    private var _binding: ActivityMainBinding? = null

    private val binding: ActivityMainBinding
        get() = checkNotNull(_binding)

    private lateinit var database: SilSilaDatabase

    private val activityScope =
        CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val activeColor = Color.parseColor("#16866C")
    private val inactiveColor = Color.parseColor("#82918B")

    // Chat Data
        // Chat Data - ডেমো ইউজার বাদ, এখন খালি থাকবে
    private val chatItems: MutableList<ChatItem> = mutableListOf()
        // Call History - ডেমো কল বাদ, এখন খালি থাকবে
    private val callItems = mutableListOf<CallItem>()

    private var selectedCallFilter = "All Calls"

    // Activity Create
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        _binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        database = SilSilaDatabase.getDatabase(this)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->

            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or
                    WindowInsetsCompat.Type.displayCutout()
            )

            v.setPadding(
                bars.left,
                bars.top,
                bars.right,
                bars.bottom
            )

            insets
        }

        setupNavigation()
        showChats()

        // Search
        binding.searchInput.addTextChangedListener(object : TextWatcher {

            override fun beforeTextChanged(
                s: CharSequence?,
                start: Int,
                count: Int,
                after: Int
            ) {}

            override fun onTextChanged(
                s: CharSequence?,
                start: Int,
                before: Int,
                count: Int
            ) {
                populateChatList()
            }

            override fun afterTextChanged(s: Editable?) {}
        })

        observeUnreadCounts()

        // New Chat
        binding.newChat.setOnClickListener {

            val intent = Intent(this, ChatActivity::class.java)
            intent.putExtra("contact_name", "SilSila User")
            startActivity(intent)
        }
    }

    // Navigation Setup
    private fun setupNavigation() {

        binding.navChats.setOnClickListener {
            showChats()
        }

        binding.navCalls.setOnClickListener {
            showCalls()
        }
        binding.navContacts.setOnClickListener { showContacts() }
        binding.navProfile.setOnClickListener { showProfile() }

        // Call Filters
        binding.callFilterAll.setOnClickListener {
            filterCalls("All Calls")
        }

        binding.callFilterMissed.setOnClickListener {
            filterCalls("Missed")
        }

        binding.callFilterIncoming.setOnClickListener {
            filterCalls("Incoming")
        }

        binding.callFilterOutgoing.setOnClickListener {
            filterCalls("Outgoing")
        }
    }

    // Show Messages Screen
    private fun showChats() {

        binding.chatsHeading.text = "Messages"

        binding.searchCard.visibility = View.VISIBLE
        binding.newChat.visibility = View.VISIBLE
        binding.chatFilters.visibility = View.VISIBLE
        binding.emptyChat.visibility = View.VISIBLE
        binding.callsScreen.visibility = View.GONE

        updateNavigation(binding.navChats)

        populateChatList()
    }

    // Show Calls Screen
    private fun showCalls() {

        binding.chatsHeading.text = "Calls"

        binding.searchCard.visibility = View.GONE
        binding.newChat.visibility = View.GONE
        binding.chatFilters.visibility = View.GONE
        binding.emptyChat.visibility = View.GONE
        binding.callsScreen.visibility = View.VISIBLE

        updateNavigation(binding.navCalls)

        filterCalls(selectedCallFilter)
    }

    // Filter Calls
    private fun filterCalls(filter: String) {

        selectedCallFilter = filter

        val filters = listOf(
            binding.callFilterAll,
            binding.callFilterMissed,
            binding.callFilterIncoming,
            binding.callFilterOutgoing
        )

        filters.forEach { item ->

            val isSelected = item.text.toString() == filter

            item.setBackground(
                GradientDrawable().apply {
                    cornerRadius = dp(24).toFloat()

                    setColor(
                        if (isSelected)
                            Color.parseColor("#E4F3ED")
                        else
                            Color.TRANSPARENT
                    )
                }
            )

            item.setTextColor(
                if (isSelected)
                    Color.parseColor("#167A55")
                else
                    Color.parseColor("#66736D")
            )

            item.setTypeface(
                null,
                if (isSelected) Typeface.BOLD else Typeface.NORMAL
            )
        }

        populateCallList()
    }

    // Populate Call List
    private fun populateCallList() {

        binding.callsListContainer.removeAllViews()

        val filteredCalls = when (selectedCallFilter) {

            "Missed" -> callItems.filter {
                it.callType == "Missed"
            }

            "Incoming" -> callItems.filter {
                it.callType == "Incoming"
            }

            "Outgoing" -> callItems.filter {
                it.callType == "Outgoing"
            }

            else -> callItems
        }

        filteredCalls.forEachIndexed { index, call ->

            val row = createCallRow(call, index)

            binding.callsListContainer.addView(row)

            if (index < filteredCalls.lastIndex) {

                val divider = View(this).apply {
                    setBackgroundColor(Color.parseColor("#E9EFEC"))
                }

                val dividerParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    dp(1)
                ).apply {
                    marginStart = dp(76)
                    marginEnd = dp(16)
                }

                binding.callsListContainer.addView(
                    divider,
                    dividerParams
                )
            }
        }
    }

    
    // Create Call Row
private fun createCallRow(
    call: CallItem,
    index: Int
): LinearLayout {

    val row = LinearLayout(this).apply {

        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL

        setPadding(dp(16), dp(12), dp(12), dp(12))

        minimumHeight = dp(78)

        isClickable = true
        isFocusable = true

        setBackgroundResource(
            android.R.drawable.list_selector_background
        )
    }

    // Avatar
    val avatar = TextView(this).apply {

        text = call.name.firstOrNull()?.uppercase() ?: "?"

        textSize = 21f
        typeface = Typeface.DEFAULT_BOLD

        setTextColor(Color.WHITE)

        gravity = Gravity.CENTER

        background = GradientDrawable().apply {

            shape = GradientDrawable.OVAL

            setColor(
                when (index % 3) {
                    0 -> Color.parseColor("#16866C")
                    1 -> Color.parseColor("#3979B9")
                    else -> Color.parseColor("#A36B9C")
                }
            )
        }
    }

    row.addView(
        avatar,
        LinearLayout.LayoutParams(dp(52), dp(52))
    )

    // Name and Call Details
    val textContainer = LinearLayout(this).apply {

        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_VERTICAL

        setPadding(dp(12), 0, dp(4), 0)
    }

    val nameText = TextView(this).apply {

        text = call.name

        textSize = 16f
        typeface = Typeface.DEFAULT_BOLD

        setTextColor(Color.parseColor("#173D34"))

        maxLines = 1
    }

    val callDetails = TextView(this).apply {

        val direction = when (call.callType) {
            "Incoming" -> "↙ Incoming"
            "Outgoing" -> "↗ Outgoing"
            else -> "↙ Missed"
        }

        text = "$direction · ${call.callMode}"

        textSize = 13f

        setTextColor(
            if (call.callType == "Missed")
                Color.parseColor("#D94B4B")
            else
                Color.parseColor("#82918B")
        )

        maxLines = 1
    }

    textContainer.addView(nameText)

    val detailsParams = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply {
        topMargin = dp(5)
    }

    textContainer.addView(callDetails, detailsParams)

    row.addView(
        textContainer,
        LinearLayout.LayoutParams(0, dp(56), 1f)
    )

    // Right Side: Time and Call Buttons
    val rightContainer = LinearLayout(this).apply {

        orientation = LinearLayout.VERTICAL
        gravity = Gravity.END or Gravity.CENTER_VERTICAL
    }

    // Call Time
    val timeText = TextView(this).apply {

        text = call.time

        textSize = 11f

        setTextColor(Color.parseColor("#82918B"))

        gravity = Gravity.END
    }

    rightContainer.addView(timeText)

    // Voice and Video Buttons
    val buttonContainer = LinearLayout(this).apply {

        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }

    // Voice Call Button
val voiceButton = ImageView(this).apply {

    setImageResource(R.drawable.ic_call)

    scaleType = ImageView.ScaleType.CENTER_INSIDE

    imageTintList = android.content.res.ColorStateList.valueOf(
        Color.parseColor("#16866C")
    )

    contentDescription = "Voice Call ${call.name}"

    isClickable = true
    isFocusable = true

    background = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(Color.parseColor("#E4F3ED"))
    }

    setOnClickListener {

        val intent = Intent(
    this@MainActivity,
    CallActivity::class.java
).apply {
    putExtra("contact_name", call.name)
    putExtra("call_type", "Audio")
}

startActivity(intent)
    }
}

buttonContainer.addView(
    voiceButton,
    LinearLayout.LayoutParams(dp(32), dp(32)).apply {
        marginStart = dp(4)
    }
)

    // Video Call Button
val videoButton = ImageView(this).apply {

    setImageResource(R.drawable.ic_video_call)

    scaleType = ImageView.ScaleType.CENTER_INSIDE

    imageTintList = android.content.res.ColorStateList.valueOf(
        Color.parseColor("#16866C")
    )

    contentDescription = "Video Call ${call.name}"

    isClickable = true
    isFocusable = true

    background = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(Color.parseColor("#E4F3ED"))
    }

    setOnClickListener {
    val intent = Intent(
        this@MainActivity,
        CallActivity::class.java
    ).apply {
        putExtra("contact_name", call.name)
        putExtra("call_type", "Video")
    }

    startActivity(intent)
    }
}

buttonContainer.addView(
    videoButton,
    LinearLayout.LayoutParams(dp(32), dp(32)).apply {
        marginStart = dp(4)
    }
)

    val buttonParams = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.WRAP_CONTENT,
        ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply {
        topMargin = dp(4)
    }

    rightContainer.addView(buttonContainer, buttonParams)

    row.addView(
        rightContainer,
        LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    )

    return row
}

// Contacts - Lock খোলা
private fun showContacts() {
    binding.chatsHeading.text = "Contacts"
    binding.searchCard.visibility = View.VISIBLE
    binding.newChat.visibility = View.GONE
    binding.chatFilters.visibility = View.GONE
    binding.emptyChat.visibility = View.GONE
    binding.callsScreen.visibility = View.GONE
    updateNavigation(binding.navContacts)
    populateChatList()
}

// Profile - Lock খোলা
private fun showProfile() {
    binding.chatsHeading.text = "Profile"
    binding.searchCard.visibility = View.GONE
    binding.newChat.visibility = View.GONE
    binding.chatFilters.visibility = View.GONE
    binding.emptyChat.visibility = View.GONE
    binding.callsScreen.visibility = View.GONE
    updateNavigation(binding.navProfile)
}

    // Update Bottom Navigation
    private fun updateNavigation(selected: TextView) {

        val navigationItems = listOf(
            binding.navChats,
            binding.navCalls,
            binding.navContacts,
            binding.navProfile
        )

        navigationItems.forEach { item ->

            item.setTextColor(
                if (item == selected) activeColor
                else inactiveColor
            )
        }
    }

    // Observe Unread Counts from Room Database
    private fun observeUnreadCounts() {

        activityScope.launch {

            database.chatDao()
                .getAllUnreadCounts()
                .collect { unreadList ->

                    val unreadMap = unreadList.associate {
                        it.chatId to it.unreadCount
                    }

                    chatItems.forEach { chat ->

                        chat.unreadCount =
                            unreadMap[chat.name] ?: 0
                    }

                    if (binding.callsScreen.visibility != View.VISIBLE) {
                        populateChatList()
                    }
                }
        }
    }

    // Populate Chat List
    private fun populateChatList() {

        binding.chatListContainer.removeAllViews()

        val searchQuery = binding.searchInput.text
            .toString()
            .trim()

        val filteredChats = chatItems.filter { chat ->

            chat.name.contains(searchQuery, ignoreCase = true) ||
                chat.lastMessage.contains(searchQuery, ignoreCase = true)
        }

        if (filteredChats.isEmpty()) {

            binding.emptyState.visibility = View.VISIBLE

            if (searchQuery.isNotEmpty()) {

                binding.emptyTitle.text = "No matching chats found"

                binding.emptyDescription.text =
                    "Try searching with another name or message."

            } else {

                binding.emptyTitle.text = "No Messages yet"

                binding.emptyDescription.text =
                    "Start a conversation with your friends and family on SilSila."
            }

            return
        }

        binding.emptyState.visibility = View.GONE

        filteredChats.forEachIndexed { index, chat ->

            val row = createChatRow(chat, index)

            binding.chatListContainer.addView(row)

            if (index < filteredChats.lastIndex) {

                val divider = View(this).apply {
                    setBackgroundColor(Color.parseColor("#E9EFEC"))
                }

                val dividerParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    dp(1)
                ).apply {
                    marginStart = dp(76)
                    marginEnd = dp(16)
                }

                binding.chatListContainer.addView(
                    divider,
                    dividerParams
                )
            }
        }
    }


// Create Chat Row
private fun createChatRow(
    chat: ChatItem,
    index: Int
): LinearLayout {

    val row = LinearLayout(this).apply {

        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL

        setPadding(dp(16), dp(10), dp(12), dp(10))

        minimumHeight = dp(78)

        isClickable = true
        isFocusable = true

        setBackgroundResource(
            android.R.drawable.list_selector_background
        )
    }

    // Profile Photo Area
    val avatarFrame = FrameLayout(this)

    val avatar = TextView(this).apply {

        text = chat.name.firstOrNull()?.uppercase() ?: "?"

        textSize = 21f
        typeface = Typeface.DEFAULT_BOLD

        setTextColor(Color.WHITE)
        gravity = Gravity.CENTER

        background = GradientDrawable().apply {

            shape = GradientDrawable.OVAL

            setColor(
                when (index % 3) {
                    0 -> Color.parseColor("#16866C")
                    1 -> Color.parseColor("#3979B9")
                    else -> Color.parseColor("#A36B9C")
                }
            )
        }
    }

    avatarFrame.addView(
        avatar,
        FrameLayout.LayoutParams(dp(52), dp(52))
    )

    // Unread Message Badge
    if (chat.unreadCount > 0) {

        val badgeText = if (chat.unreadCount > 9) {
            "9+"
        } else {
            chat.unreadCount.toString()
        }

        val badge = TextView(this).apply {

            text = badgeText
            textSize = 10f
            typeface = Typeface.DEFAULT_BOLD

            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER

            setPadding(dp(4), 0, dp(4), 0)

            minWidth = dp(20)
            minHeight = dp(20)

            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#D93025"))
            }
        }

        avatarFrame.addView(
            badge,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                dp(20),
                Gravity.TOP or Gravity.END
            )
        )
    }

    row.addView(
        avatarFrame,
        LinearLayout.LayoutParams(dp(56), dp(56))
    )

    // Name, Latest Message and Time
    val textContainer = LinearLayout(this).apply {

        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_VERTICAL

        setPadding(dp(12), 0, dp(6), 0)
    }

    val nameText = TextView(this).apply {

        text = chat.name
        textSize = 16f

        typeface = Typeface.DEFAULT_BOLD
        setTextColor(Color.parseColor("#173D34"))

        maxLines = 1
    }

    val messageText = TextView(this).apply {

        text = chat.lastMessage
        textSize = 13f

        setTextColor(Color.parseColor("#82918B"))

        maxLines = 1
        ellipsize = android.text.TextUtils.TruncateAt.END
    }

    val timeText = TextView(this).apply {

        text = chat.time
        textSize = 11f

        setTextColor(Color.parseColor("#82918B"))
        maxLines = 1
    }

    textContainer.addView(nameText)

    textContainer.addView(
        messageText,
        LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = dp(4)
        }
    )

    textContainer.addView(
        timeText,
        LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = dp(3)
        }
    )

    row.addView(
        textContainer,
        LinearLayout.LayoutParams(0, dp(72), 1f)
    )

    // Count missed calls for this contact
    val missedAudioCount = callItems.count {
    it.name == chat.name &&
    it.callType == "Missed" &&
    it.callMode == "Voice"
}

val missedVideoCount = callItems.count {
    it.name == chat.name &&
    it.callType == "Missed" &&
    it.callMode == "Video"
}

    // Create Audio / Video Call Icon with Badge
    fun createCallIcon(
        iconRes: Int,
        missedCount: Int,
        label: String
    ): FrameLayout {

        val iconFrame = FrameLayout(this)

        val icon = ImageView(this).apply {

            setImageResource(iconRes)

            imageTintList =
                android.content.res.ColorStateList.valueOf(
                    Color.parseColor("#16866C")
                )

            scaleType = ImageView.ScaleType.FIT_CENTER

            setPadding(dp(5), dp(5), dp(5), dp(5))

            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#E4F3EE"))
            }

            contentDescription = label
        }

        iconFrame.addView(
            icon,
            FrameLayout.LayoutParams(dp(36), dp(36))
        )

        // Red Missed Call Badge
        if (missedCount > 0) {

            val badgeText = if (missedCount > 9) {
                "9+"
            } else {
                missedCount.toString()
            }

            val badge = TextView(this).apply {

                text = badgeText
                textSize = 8f

                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE)

                gravity = Gravity.CENTER

                minWidth = dp(15)
                minHeight = dp(15)

                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.parseColor("#D93025"))
                }
            }

            iconFrame.addView(
                badge,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    dp(15),
                    Gravity.TOP or Gravity.END
                )
            )
        }

        iconFrame.setOnClickListener {

    val intent = Intent(
        this@MainActivity,
        CallActivity::class.java
    ).apply {

        putExtra("contact_name", chat.name)

        putExtra(
            "call_type",
            if (label == "Audio") "Audio" else "Video"
        )
    }

    startActivity(intent)
    
        }

        return iconFrame
    }

    // Audio Call Icon
    val audioCallIcon = createCallIcon(
        R.drawable.ic_call,
        missedAudioCount,
        "Audio"
    )

    // Video Call Icon
    val videoCallIcon = createCallIcon(
        R.drawable.ic_video_call,
        missedVideoCount,
        "Video"
    )

    row.addView(
        audioCallIcon,
        LinearLayout.LayoutParams(dp(38), dp(42)).apply {
            marginStart = dp(3)
        }
    )
    
    row.addView(
        videoCallIcon,
        LinearLayout.LayoutParams(dp(38), dp(42)).apply {
            marginStart = dp(5)
        }
    )

    // Open Chat
    row.setOnClickListener {

        val intent = Intent(this, ChatActivity::class.java)

        intent.putExtra("contact_name", chat.name)

        startActivity(intent)
    }

    return row
}

    // Activity Destroy
    override fun onDestroy() {

        activityScope.cancel()

        super.onDestroy()

        _binding = null
    }
        // Convert dp to pixels
    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
}
