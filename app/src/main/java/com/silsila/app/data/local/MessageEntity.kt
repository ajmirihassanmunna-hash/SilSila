package com.silsila.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "messages")
data class MessageEntity(

    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val chatId: String,

    val senderName: String,

    val messageText: String,

    val isSentByMe: Boolean,

    val isRead: Boolean = false,

    // Delivery and Read information
    val deliveredAt: Long? = null,
    val readAt: Long? = null,

    // Original message ID for Reply
    val replyToMessageId: Long? = null,

    // Forward message information
    val isForwarded: Boolean = false,

    val originalSenderName: String? = null,

    // Message edit information
    val isEdited: Boolean = false,

    // Original sent timestamp
    val timestamp: Long
)
