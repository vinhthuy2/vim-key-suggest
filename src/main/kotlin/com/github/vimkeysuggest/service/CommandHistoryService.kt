package com.github.vimkeysuggest.service

import com.github.vimkeysuggest.model.CommandRecord
import com.github.vimkeysuggest.model.VimMode
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.*

/**
 * Persists Vim command history across IDE restarts.
 * Tracks both completed and canceled (ESC) command sequences.
 */
@Service(Service.Level.APP)
@State(
    name = "VimKeySuggestHistory",
    storages = [Storage("vimKeySuggestHistory.xml")]
)
class CommandHistoryService : PersistentStateComponent<CommandHistoryService.State> {

    data class HistoryEntry(
        var keys: String = "",
        var mode: String = "NORMAL",
        var timestamp: Long = 0L,
        var completed: Boolean = true,
    )

    data class State(
        var entries: MutableList<HistoryEntry> = mutableListOf(),
        var maxSize: Int = MAX_HISTORY_SIZE,
    )

    private var myState = State()
    private val listeners: MutableList<() -> Unit> = mutableListOf()

    companion object {
        const val MAX_HISTORY_SIZE = 10

        fun getInstance(): CommandHistoryService {
            return ApplicationManager.getApplication().getService(CommandHistoryService::class.java)
        }
    }

    override fun getState(): State = myState

    override fun loadState(state: State) {
        myState = state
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

    fun recordCommand(keys: String, mode: VimMode, completed: Boolean) {
        if (keys.isBlank()) return

        val entry = HistoryEntry(
            keys = keys,
            mode = mode.name,
            timestamp = System.currentTimeMillis(),
            completed = completed,
        )
        myState.entries.add(0, entry) // Most recent first

        // Trim to max size
        while (myState.entries.size > myState.maxSize) {
            myState.entries.removeLast()
        }

        notifyListeners()
    }

    fun getHistory(): List<CommandRecord> {
        return myState.entries.map { entry ->
            CommandRecord(
                keys = entry.keys,
                mode = try { VimMode.valueOf(entry.mode) } catch (_: Exception) { VimMode.NORMAL },
                timestamp = entry.timestamp,
                completed = entry.completed,
            )
        }
    }

    fun clearHistory() {
        myState.entries.clear()
        notifyListeners()
    }
}
