package com.github.vimkeysuggest.model

/**
 * The main key tree that maps partial key sequences to possible completions
 * for each Vim mode. Call [getSuggestions] with the current mode and typed keys
 * to get what comes next.
 */
class VimKeyTree {

    private val trees: Map<VimMode, MutableMap<String, VimKeyNode>> = mapOf(
        VimMode.NORMAL to mutableMapOf(),
        VimMode.VISUAL to mutableMapOf(),
        VimMode.VISUAL_LINE to mutableMapOf(),
        VimMode.VISUAL_BLOCK to mutableMapOf(),
        VimMode.OPERATOR_PENDING to mutableMapOf(),
    )

    /**
     * Register a key sequence for the given mode.
     * E.g., register(NORMAL, ["d"], "delete (operator)", OPERATOR, isTerminal=false)
     * then register(OPERATOR_PENDING, ["w"], "word forward", MOTION)
     */
    fun register(mode: VimMode, keys: List<String>, description: String, category: KeyCategory, isTerminal: Boolean = true) {
        val root = trees[mode] ?: return
        if (keys.isEmpty()) return

        var currentMap = root
        for (i in 0 until keys.size - 1) {
            val key = keys[i]
            val node = currentMap.getOrPut(key) {
                VimKeyNode(key = key, description = "", isTerminal = false)
            }
            currentMap = node.children
        }

        val lastKey = keys.last()
        currentMap[lastKey] = VimKeyNode(
            key = lastKey,
            description = description,
            category = category,
            isTerminal = isTerminal,
        )
    }

    /**
     * Given the current mode and the keys typed so far, return the possible next keys.
     * Returns empty list if the sequence doesn't match any known prefix.
     */
    fun getSuggestions(mode: VimMode, typedKeys: List<String>): List<VimKeyNode> {
        val root = trees[mode] ?: return emptyList()

        var currentMap = root
        for (key in typedKeys) {
            val node = currentMap[key] ?: return emptyList()
            currentMap = node.children
        }

        return currentMap.values.toList()
    }

    /**
     * Get all top-level keys for a mode (suggestions when no keys have been typed).
     */
    fun getRootKeys(mode: VimMode): List<VimKeyNode> {
        return trees[mode]?.values?.toList() ?: emptyList()
    }
}
