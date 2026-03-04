package com.github.vimkeysuggest.service

import com.github.vimkeysuggest.keymap.buildDefaultKeyTree
import com.github.vimkeysuggest.model.VimKeyNode
import com.github.vimkeysuggest.model.VimKeyTree
import com.github.vimkeysuggest.model.VimMode
import com.github.vimkeysuggest.ui.WhichKeyPopup
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.Service
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.fileEditor.TextEditor
import com.intellij.openapi.project.ProjectManager
import java.awt.KeyEventPostProcessor
import java.awt.KeyboardFocusManager
import java.awt.event.KeyEvent
import javax.swing.SwingUtilities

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

    private val log = Logger.getInstance(VimKeySuggestService::class.java)

    private val keyTree: VimKeyTree = buildDefaultKeyTree()
    private var currentMode: VimMode = VimMode.NORMAL
    private val listeners: MutableList<() -> Unit> = mutableListOf()

    // Our own key buffer — tracks keys typed in command modes
    private val keyBuffer: MutableList<String> = mutableListOf()
    private var keyProcessorInstalled = false

    // Which-Key floating popup
    private val whichKeyPopup = WhichKeyPopup()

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
        // Update popup on every state change (keystroke, mode change, command completion)
        syncPopup()
    }

    private fun isAppActive(): Boolean {
        return try {
            ApplicationManager.getApplication().isActive
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Install a global KeyEventPostProcessor to capture keystrokes AFTER normal dispatch.
     * Uses post-processor instead of dispatcher to avoid interfering with AWT focus
     * management (dispatchers sit in the critical path and can cause freezes on
     * macOS window activation).
     */
    fun installKeyProcessor() {
        if (keyProcessorInstalled) return
        keyProcessorInstalled = true

        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventPostProcessor(
            KeyEventPostProcessor { e ->
                if (!isAppActive()) return@KeyEventPostProcessor false
                if (e.id == KeyEvent.KEY_TYPED && currentMode != VimMode.INSERT && currentMode != VimMode.REPLACE) {
                    val ch = e.keyChar
                    if (ch != KeyEvent.CHAR_UNDEFINED && !ch.isISOControl()) {
                        keyBuffer.add(ch.toString())
                        log.info("WhichKey: key '${ch}' added, buffer=${keyBuffer}, mode=$currentMode")
                        notifyListeners()
                    }
                }
                false
            }
        )
    }

    fun onModeChanged(mode: VimMode) {
        val old = currentMode
        currentMode = mode
        if (!isAppActive()) return
        log.info("WhichKey: mode $old → $mode, buffer=$keyBuffer")
        notifyListeners()
        RegisterService.getInstance().notifyChanged()
    }

    /**
     * Called when IdeaVim finishes executing a command.
     * Records the buffered keys as a completed command.
     */
    fun onCommandExecuted() {
        if (keyBuffer.isNotEmpty()) {
            val keys = keyBuffer.joinToString("")
            log.info("WhichKey: command executed '$keys'")
            CommandHistoryService.getInstance().recordCommand(keys, currentMode, completed = true)
            keyBuffer.clear()
        }
        notifyListeners()
        RegisterService.getInstance().notifyChanged()
    }

    /**
     * Called when a key sequence is canceled (ESC mid-sequence).
     */
    fun onSequenceCanceled() {
        if (keyBuffer.isNotEmpty()) {
            val keys = keyBuffer.joinToString("")
            log.info("WhichKey: sequence canceled '$keys'")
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

    // ─── Popup Management ───────────────────────────────────────────────────

    /**
     * Synchronizes the popup state with the current buffer/mode/suggestions.
     * Called on every state change via notifyListeners.
     * Uses invokeLater to ensure we run after the current event dispatch completes,
     * so that both key capture AND mode change have been processed.
     */
    private fun syncPopup() {
        SwingUtilities.invokeLater {
            // Don't touch popups when the app is not focused — creating a popup
            // while the window is deactivated causes an infinite cancel/recreate cycle
            // (setCancelOnWindowDeactivation immediately cancels, which triggers events,
            // which calls syncPopup again).
            if (!isAppActive()) {
                whichKeyPopup.hide()
                return@invokeLater
            }

            if (keyBuffer.isEmpty()) {
                if (whichKeyPopup.isVisible()) {
                    log.info("WhichKey: hiding popup (buffer empty)")
                    whichKeyPopup.hide()
                }
                return@invokeLater
            }

            val editor = getActiveEditor()
            if (editor == null) {
                log.info("WhichKey: no active editor found")
                return@invokeLater
            }

            val suggestions = getCurrentSuggestions()
            if (suggestions.isEmpty()) {
                log.info("WhichKey: no suggestions for buffer=$keyBuffer, mode=$currentMode")
                whichKeyPopup.hide()
                return@invokeLater
            }

            log.info("WhichKey: showing popup with ${suggestions.size} suggestions, buffer=$keyBuffer, mode=$currentMode")
            whichKeyPopup.showOrUpdate(editor, currentMode, getTypedKeysDisplay(), suggestions)
        }
    }

    private fun getActiveEditor(): Editor? {
        for (project in ProjectManager.getInstance().openProjects) {
            val fileEditor = FileEditorManager.getInstance(project).selectedEditor
            if (fileEditor is TextEditor) {
                return fileEditor.editor
            }
        }
        return null
    }
}
