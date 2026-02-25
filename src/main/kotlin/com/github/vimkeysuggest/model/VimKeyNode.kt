package com.github.vimkeysuggest.model

/**
 * A node in the Vim key tree. Each node represents a key in a sequence,
 * with children representing possible next keys.
 *
 * @param key The key character/string this node represents (e.g., "d", "w", "gg")
 * @param description What this key does at this point in the sequence (e.g., "delete line")
 * @param category Grouping for UI display (e.g., "motion", "operator", "text-object")
 * @param isTerminal True if this key completes a command (no further keys needed)
 * @param children Possible next keys after this one
 */
data class VimKeyNode(
    val key: String,
    val description: String,
    val category: KeyCategory = KeyCategory.OTHER,
    val isTerminal: Boolean = true,
    val children: MutableMap<String, VimKeyNode> = mutableMapOf()
)

enum class KeyCategory(val displayName: String) {
    MOTION("Motion"),
    OPERATOR("Operator"),
    TEXT_OBJECT("Text Object"),
    SCROLL("Scroll"),
    SEARCH("Search"),
    MARK("Mark"),
    FOLD("Fold"),
    WINDOW("Window"),
    OTHER("Other");
}
