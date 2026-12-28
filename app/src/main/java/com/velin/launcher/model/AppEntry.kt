package com.velin.launcher.model

import androidx.compose.runtime.Immutable

@Immutable
data class AppEntry(
    val packageName: String,
    val className: String,
    val originalLabel: String,
    val customLabel: String? = null,
    val normalizedSearchText: String
) {
    val componentKey: String
        get() = "$packageName/$className"

    val displayLabel: String
        get() = customLabel?.takeIf { it.isNotBlank() } ?: originalLabel
}
