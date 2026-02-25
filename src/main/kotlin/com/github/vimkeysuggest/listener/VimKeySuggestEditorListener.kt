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
 * Uses ModeChangeListener for mode tracking and KeyHandler command listener
 * for detecting when commands complete (to reset the key buffer).
 */
class VimKeySuggestEditorListener : FileEditorManagerListener {

    private var initialized = false

    override fun fileOpened(source: FileEditorManager, file: VirtualFile) {
        ensureInitialized()
    }

    override fun selectionChanged(event: FileEditorManagerEvent) {
        ensureInitialized()
        // Sync mode on editor switch
        syncCurrentMode()
    }

    private fun ensureInitialized() {
        if (initialized) return
        initialized = true

        // Register mode change listener with IdeaVim
        injector.listenersNotifier.modeChangeListeners.add(object : ModeChangeListener {
            override fun modeChanged(editor: VimEditor, oldMode: Mode) {
                val service = VimKeySuggestService.getInstance()
                val newMode = mapIdeaVimMode(editor.mode)
                service.onModeChanged(newMode)
            }
        })

        // Register command listener — fires when a command completes
        KeyHandler.getInstance().addCommandListener {
            val service = VimKeySuggestService.getInstance()
            service.onCommandExecuted()
        }

        // Sync initial mode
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
