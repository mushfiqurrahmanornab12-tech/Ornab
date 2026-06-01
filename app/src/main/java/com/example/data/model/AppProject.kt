package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "app_projects")
data class AppProject(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val category: String,
    val themeColor: String, // Hex code (e.g., "#6366F1")
    val isDarkTheme: Boolean,
    val screensJson: String, // JSON list of screens which contain widgets
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
