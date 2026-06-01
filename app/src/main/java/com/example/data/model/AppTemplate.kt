package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "app_templates")
data class AppTemplate(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val category: String,
    val rating: Float,
    val downloads: Int,
    val previewImage: String, // e.g. "shopping_cart", "chat_bubble", etc.
    val rawConfigJson: String,
    val isUserPublished: Boolean = false,
    val author: String = "AppForge AI"
)
