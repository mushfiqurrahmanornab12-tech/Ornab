package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "chat_messages")
data class ChatMessage(
    @PrimaryKey val id: String,
    val projectId: String,
    val sender: String, // "user", "ai"
    val content: String,
    val timestamp: Long = System.currentTimeMillis()
)
