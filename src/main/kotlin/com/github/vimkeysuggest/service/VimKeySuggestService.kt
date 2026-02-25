package com.github.vimkeysuggest.service

import com.github.vimkeysuggest.keymap.buildDefaultKeyTree
import com.github.vimkeysuggest.model.VimKeyNode
import com.github.vimkeysuggest.model.VimKeyTree
import com.github.vimkeysuggest.model.VimMode
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.Service
import java.awt.KeyEventDispatcher
import java.awt.KeyboardFocusManager
import java.awt.event.KeyEvent

/**
 * Application-level service that tracks partial Vim key sequences and provides suggestions.
 *
 * Uses a KeyEventPostProcessor to capture all keystrokes (even those consumed by IdeaVim),
 * building our own key buffer. The buffer is recorded and cleared when:
 * - IdeaVim's command listener fires (command completed)
 * - Mode changes from OP_PENDING/VISUAL back to NORMAL (ESC / canceled)
 */
@Service(Service.Level.APP)
class VimKeySuggestService {

    private val keyTree: VimKeyTree = buildDefaultKeyTree()
    private var currentMode: VimMode = VimMode.NORMAL
    private val listeners: MutableList<() -> Unit> = mutableListOf()

    // Our own key buffer — tracks keys typed in command modes
    private val keyBuffer: MutableList<String> = mutableListOf()
    private var keyProcessorInstalled = false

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

    /**
     * Install a global KeyEventDispatcher to capture keystrokes BEFORE IdeaVim processes them.
     * This ensures our buffer has the keys before command/mode-change listeners fire.
     */
    fun installKeyProcessor() {
        if (keyProcessorInstalled) return
        keyProcessorInstalled = true

        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(
            KeyEventDispatcher { e ->
                if (e.id == KeyEvent.KEY_TYPED && currentMode != VimMode.INSERT && currentMode != VimMode.REPLACE) {
                    val ch = e.keyChar
                    if (ch != KeyEvent.CHAR_UNDEFINED && !ch.isISOControl()) {
                        keyBuffer.add(ch.toString())
                        notifyListeners()
                    }
                }
                false // don't consume — let IdeaVim still handle it
            }
        )
    }

    fun onModeChanged(mode: VimMode) {
        currentMode = mode
        notifyListeners()
    }

    /**
     * Called when IdeaVim finishes executing a command.
     * Records the buffered keys as a completed command.
     */
    fun onCommandExecuted() {
        if (keyBuffer.isNotEmpty()) {
            val keys = keyBuffer.joinToString("")
            CommandHistoryService.getInstance().recordCommand(keys, currentMode, completed = true)
            keyBuffer.clear()
        }
        notifyListeners()
    }

    /**
     * Called when a key sequence is canceled (ESC mid-sequence).
     */
    fun onSequenceCanceled() {
        if (keyBuffer.isNotEmpty()) {
            val keys = keyBuffer.joinToString("")
            CommandHistoryService.getInstance().recordCommand(keys, currentMode, completed = false)
            keyBuffer.clear()
        }
        notifyListeners()
    }

    /**
     * Called on mode changes that indicate a reset without record
     * (e.g., entering INSERT mode — the 'i' keystroke is a command, not something to record separately).
     */
    fun resetBuffer() {
        keyBuffer.clear()
    }

    fun getCurrentMode(): VimMode = currentMode

    fun getTypedKeys(): List<String> = keyBuffer.toList()

    fun getTypedKeysDisplay(): String {
        return if (keyBuffer.isEmpty()) "" else keyBuffer.joinToString("")
    }

    /**
     * Returns suggestions for the current state — either filtered by typed keys,
     * or all root keys if nothing has been typed.
     */
    fun getCurrentSuggestions(): List<VimKeyNode> {
        val typed = keyBuffer.toList()
        return if (typed.isEmpty()) {
            keyTree.getRootKeys(currentMode)
        } else {
            val suggestions = keyTree.getSuggestions(currentMode, typed)
            if (suggestions.isEmpty() && currentMode == VimMode.OPERATOR_PENDING) {
                keyTree.getRootKeys(VimMode.OPERATOR_PENDING)
            } else {
                suggestions
            }
        }
    }
}
