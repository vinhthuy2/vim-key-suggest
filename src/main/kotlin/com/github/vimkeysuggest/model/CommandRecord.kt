package com.github.vimkeysuggest.model

/**
 * A record of a Vim command that was executed or canceled.
 */
data class CommandRecord(
    val keys: String,
    val mode: VimMode,
    val timestamp: Long = System.currentTimeMillis(),
    val completed: Boolean = true,
) {
    val statusLabel: String get() = if (completed) "OK" else "ESC"
}
