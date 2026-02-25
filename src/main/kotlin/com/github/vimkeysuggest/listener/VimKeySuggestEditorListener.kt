package com.github.vimkeysuggest.listener

import com.github.vimkeysuggest.model.VimMode
import com.github.vimkeysuggest.service.VimKeySuggestService
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.fileEditor.FileEditorManagerEvent
import com.intellij.openapi.fileEditor.FileEditorManagerListener
import com.intellij.openapi.vfs.VirtualFile
import com.maddyhome.idea.vim.KeyHandler
import com.maddyhome.idea.vim.api.VimEditor
import com.maddyhome.idea.vim.api.injector
import com.maddyhome.idea.vim.common.ModeChangeListener
import com.maddyhome.idea.vim.state.mode.Mode

/**
 * Integrates with IdeaVim's native API to track mode changes and key sequences.
 * Uses ModeChangeListener for mode tracking, KeyHandler command listener
 * for completed commands, and a KeyEventPostProcessor for keystroke capture.
 */
class VimKeySuggestEditorListener : FileEditorManagerListener {

    private var initialized = false

    override fun fileOpened(source: FileEditorManager, file: VirtualFile) {
        ensureInitialized()
    }

    override fun selectionChanged(event: FileEditorManagerEvent) {
        ensureInitialized()
        syncCurrentMode()
    }

    private fun ensureInitialized() {
        if (initialized) return
        initialized = true

        val service = VimKeySuggestService.getInstance()

        // Install our global key event processor to capture keystrokes
        service.installKeyProcessor()

        // Register mode change listener with IdeaVim
        injector.listenersNotifier.modeChangeListeners.add(object : ModeChangeListener {
            override fun modeChanged(editor: VimEditor, oldMode: Mode) {
                val newVimMode = mapIdeaVimMode(editor.mode)
                val oldVimMode = mapIdeaVimMode(oldMode)

                when {
                    // OP_PENDING → NORMAL: operator+motion completed (dw, y$, etc.)
                    oldVimMode == VimMode.OPERATOR_PENDING && newVimMode == VimMode.NORMAL ->
                        service.onCommandExecuted()

                    // OP_PENDING → INSERT: change command completed (cw, cc, etc.)
                    oldVimMode == VimMode.OPERATOR_PENDING && newVimMode == VimMode.INSERT ->
                        service.onCommandExecuted()

                    // VISUAL/V-LINE/V-BLOCK → NORMAL: either completed or canceled
                    // (visual operators like d/y in visual mode trigger this)
                    (oldVimMode == VimMode.VISUAL || oldVimMode == VimMode.VISUAL_LINE ||
                     oldVimMode == VimMode.VISUAL_BLOCK) && newVimMode == VimMode.NORMAL ->
                        service.onSequenceCanceled()

                    // Entering INSERT/REPLACE from NORMAL: record the entry command (i, a, o, etc.)
                    oldVimMode == VimMode.NORMAL && (newVimMode == VimMode.INSERT || newVimMode == VimMode.REPLACE) ->
                        service.onCommandExecuted()
                }

                service.onModeChanged(newVimMode)
            }
        })

        // Command listener — fires when IdeaVim completes any command.
        // This catches motions (w, b, gg) and simple commands (x, dd, p)
        // that stay in NORMAL mode (no mode change).
        // Skip if in OP_PENDING — those are handled by the mode change listener
        // (otherwise ESC in OP_PENDING gets recorded as completed).
        KeyHandler.getInstance().addCommandListener {
            if (service.getCurrentMode() != VimMode.OPERATOR_PENDING) {
                service.onCommandExecuted()
            }
        }

        syncCurrentMode()
    }

    private fun syncCurrentMode() {
        try {
            val mode = mapIdeaVimMode(injector.vimState.mode)
            VimKeySuggestService.getInstance().onModeChanged(mode)
        } catch (_: Exception) {
            // IdeaVim not ready yet
        }
    }
}

fun mapIdeaVimMode(mode: Mode): VimMode {
    return when (mode) {
        is Mode.NORMAL -> VimMode.NORMAL
        is Mode.INSERT -> VimMode.INSERT
        is Mode.REPLACE -> VimMode.REPLACE
        is Mode.VISUAL -> {
            when (mode.selectionType.name) {
                "LINE_WISE" -> VimMode.VISUAL_LINE
                "BLOCK_WISE" -> VimMode.VISUAL_BLOCK
                else -> VimMode.VISUAL
            }
        }
        is Mode.SELECT -> VimMode.VISUAL
        is Mode.CMD_LINE -> VimMode.COMMAND_LINE
        is Mode.OP_PENDING -> VimMode.OPERATOR_PENDING
        else -> VimMode.NORMAL
    }
}
