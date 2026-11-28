package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tool_history")
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val toolId: String,
    val toolTitle: String,
    val summary: String,
    val successCount: Int,
    val slowCount: Int,
    val failCount: Int,
    val outputPreview: String,
    val timestampMillis: Long = System.currentTimeMillis()
)
