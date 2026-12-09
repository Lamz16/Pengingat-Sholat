package com.example.domain.model

enum class ReminderType {
    RING,
    SILENT;

    companion object {
        fun fromNameOrDefault(raw: String?): ReminderType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: RING
    }
}
