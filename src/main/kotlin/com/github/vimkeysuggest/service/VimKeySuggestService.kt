package com.github.vimkeysuggest.service

import com.github.vimkeysuggest.keymap.buildDefaultKeyTree
import com.github.vimkeysuggest.model.VimKeyNode
import com.github.vimkeysuggest.model.VimKeyTree
import com.github.vimkeysuggest.model.VimMode
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.Service
import com.maddyhome.idea.vim.KeyHandler
import javax.swing.KeyStroke

/**
 * Application-level service that tracks partial Vim key sequences and provides suggestions.
 * Reads the current key sequence from IdeaVim's KeyHandler/CommandBuilder,
 * and uses our key tree to provide possible next keys.
 */
@Service(Service.Level.APP)
class VimKeySuggestService {

    private val keyTree: VimKeyTree = buildDefaultKeyTree()
    private var currentMode: VimMode = VimMode.NORMAL
    private val listeners: MutableList<() -> Unit> = mutableListOf()

    companion object {
        fun getInstance(): VimKeySuggestService {
            return ApplicationManager.getApplication().getService(VimKeySuggestService::class.java)
        }
    }

    fun addListener(listener: () -> Unit) {
        listeners.add(listener)
    }

    fun removeListener(listener: () -> Unit) {
        listeners.remove(listener)
    }

    private fun notifyListeners() {
        listeners.forEach { it() }
    }

    fun onModeChanged(mode: VimMode) {
        currentMode = mode
        notifyListeners()
    }

    /**
     * Called when IdeaVim finishes executing a command.
     * We notify listeners so the UI updates (the typed keys will now be empty).
     */
    fun onCommandExecuted() {
        notifyListeners()
    }

    fun getCurrentMode(): VimMode = currentMode

    /**
     * Read the current partial key sequence from IdeaVim's CommandBuilder.
     * This is the live state of what the user has typed so far.
     */
    fun getTypedKeys(): List<String> {
        return try {
            val keyHandler = KeyHandler.getInstance()
            val commandBuilder = keyHandler.keyHandlerState.commandBuilder
            val keys: Iterable<KeyStroke> = commandBuilder.keys
            keys.map { keystrokeToString(it) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun getTypedKeysDisplay(): String {
        val keys = getTypedKeys()
        return if (keys.isEmpty()) "" else keys.joinToString("")
    }

    /**
     * Returns suggestions for the current state — either filtered by typed keys,
     * or all root keys if nothing has been typed.
     */
    fun getCurrentSuggestions(): List<VimKeyNode> {
        val typed = getTypedKeys()
        return if (typed.isEmpty()) {
            keyTree.getRootKeys(currentMode)
        } else {
            val suggestions = keyTree.getSuggestions(currentMode, typed)
            // If no match in current mode, try operator-pending
            // (e.g., user typed 'd' in NORMAL, now in OP_PENDING for the motion)
            if (suggestions.isEmpty() && currentMode == VimMode.OPERATOR_PENDING && typed.size >= 1) {
                // Show operator-pending suggestions for the motion part
                keyTree.getRootKeys(VimMode.OPERATOR_PENDING)
            } else {
                suggestions
            }
        }
    }

    private fun keystrokeToString(ks: KeyStroke): String {
        val c = ks.keyChar
        return if (c != java.awt.event.KeyEvent.CHAR_UNDEFINED && c.code != 0) {
            c.toString()
        } else {
            // For special keys, use the key code name
            java.awt.event.KeyEvent.getKeyText(ks.keyCode)
        }
    }
}
