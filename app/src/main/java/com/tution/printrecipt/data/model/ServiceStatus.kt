package com.tution.printrecipt.data.model

import androidx.compose.ui.graphics.Color

enum class ServiceStatus {
    COMPLETED,
    MISSED,
    DUE;

    fun getDisplayName(): String = name.lowercase().capitalize()

    fun getColor(): Color = when(this) {
        COMPLETED -> Color(0xFF4CAF50)  // Green
        MISSED -> Color(0xFFF44336)     // Red
        DUE -> Color(0xFFFF9800)        // Orange
    }
}