package com.silsila.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: MessageEntity)

    @Query("SELECT * FROM messages WHERE chatId = :chatId ORDER BY timestamp ASC")
    fun getMessages(chatId: String): Flow<List<MessageEntity>>

    @Query("DELETE FROM messages WHERE chatId = :chatId")
    suspend fun deleteChatMessages(chatId: String)

    // Delete a single message
    @Query("DELETE FROM messages WHERE id = :messageId")
    suspend fun deleteMessage(messageId: Long)

    @Query("SELECT COUNT(*) FROM messages WHERE chatId = :chatId")
    suspend fun getMessageCount(chatId: String): Int

    // Unread message count
    @Query("""
        SELECT COUNT(*) FROM messages
        WHERE chatId = :chatId
        AND isSentByMe = 0
        AND isRead = 0
    """)
    fun getUnreadCount(chatId: String): Flow<Int>

    // Mark all incoming messages as read
    @Query("""
        UPDATE messages
        SET isRead = 1,
            readAt = CASE
                WHEN readAt IS NULL THEN :readTime
                ELSE readAt
            END
        WHERE chatId = :chatId
        AND isSentByMe = 0
    """)
    suspend fun markMessagesAsRead(
        chatId: String,
        readTime: Long = System.currentTimeMillis()
    )

    // Mark one message as delivered
    @Query("""
        UPDATE messages
        SET deliveredAt = :deliveredTime
        WHERE id = :messageId
        AND isSentByMe = 1
        AND deliveredAt IS NULL
    """)
    suspend fun markMessageAsDelivered(
        messageId: Long,
        deliveredTime: Long = System.currentTimeMillis()
    )

    // Mark one message as read
    @Query("""
        UPDATE messages
        SET isRead = 1,
            readAt = :readTime
        WHERE id = :messageId
        AND isSentByMe = 1
        AND readAt IS NULL
    """)
    suspend fun markMessageAsRead(
        messageId: Long,
        readTime: Long = System.currentTimeMillis()
    )

    // Get all unread counts
    @Query("""
        SELECT chatId, COUNT(*) AS unreadCount
        FROM messages
        WHERE isSentByMe = 0
        AND isRead = 0
        GROUP BY chatId
    """)
    fun getAllUnreadCounts(): Flow<List<UnreadCount>>

    // Get all chat IDs for Forward selection
    @Query("SELECT DISTINCT chatId FROM messages ORDER BY chatId ASC")
    fun getAllChatIds(): Flow<List<String>>

    // Edit an existing sent message
    @Query("""
        UPDATE messages
        SET messageText = :newText,
            isEdited = 1
        WHERE id = :messageId
        AND isSentByMe = 1
        AND isForwarded = 0
    """)
    suspend fun updateMessage(
        messageId: Long,
        newText: String
    )
    // Get a single message by ID
    @Query("SELECT * FROM messages WHERE id = :messageId LIMIT 1")
    suspend fun getMessageById(messageId: Long): MessageEntity?
}
