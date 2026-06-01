package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "build_history")
data class BuildHistory(
    @PrimaryKey val id: String,
    val projectId: String,
    val apkName: String,
    val version: String,
    val status: String, // "completed", "failed", "building", "pending"
    val timestamp: Long = System.currentTimeMillis(),
    val downloadUrl: String = ""
)
