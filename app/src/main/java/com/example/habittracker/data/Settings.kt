package com.example.habittracker.data

import kotlinx.serialization.Serializable

@Serializable
data class AppSettings(
    /** AppTheme name, lowercase; "system" by default. */
    val theme: String = "system",
)
