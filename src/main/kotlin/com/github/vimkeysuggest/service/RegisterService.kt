package com.github.vimkeysuggest.service

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.Service
import com.intellij.openapi.diagnostic.Logger
import com.maddyhome.idea.vim.api.injector
import com.maddyhome.idea.vim.register.Register
import javax.swing.SwingUtilities

/**
 * Snapshot of a single Vim register for display in the UI.
 *
 * @param name     The register character (a-z, 0-9, or special like `"`, `*`, `+`).
 * @param content  Truncated, display-safe preview of the register text
 *                 (newlines → ↵, tabs → ⇥, long content → ellipsis).
 * @param type     One of "charwise", "linewise", "blockwise", or "macro".
 * @param isMacro  True if the register likely contains a recorded macro
 *                 (named register with control characters in its content).
 */
data class RegisterInfo(
    val name: Char,
    val content: String,
    val type: String,
    val isMacro: Boolean
)

/**
 * Application-level service that reads IdeaVim register contents for display in the tool window.
 *
 * Polls `injector.registerGroup` on demand — there is no dedicated "register changed" event
 * in IdeaVim, so [VimKeySuggestService] calls [notifyChanged] after commands and mode changes
 * to trigger UI refreshes.
 */
@Service(Service.Level.APP)
class RegisterService {

    private val log = Logger.getInstance(RegisterService::class.java)
    private val listeners: MutableList<() -> Unit> = mutableListOf()

    companion object {
        private const val MAX_CONTENT_LENGTH = 60

        private val NAMED_REGISTERS = ('a'..'z').toList()
        private val NUMBERED_REGISTERS = ('0'..'9').toList()
        private val SPECIAL_REGISTERS = listOf('"', '*', '+', '/', ':', '.', '-', '_', '#', '%')

        fun getInstance(): RegisterService {
            return ApplicationManager.getApplication().getService(RegisterService::class.java)
        }
    }

    fun addListener(listener: () -> Unit) {
        listeners.add(listener)
    }

    fun removeListener(listener: () -> Unit) {
        listeners.remove(listener)
    }

    fun notifyChanged() {
        SwingUtilities.invokeLater {
            listeners.forEach { it() }
        }
    }

    @Suppress("DEPRECATION")
    fun getRegisters(): List<RegisterInfo> {
        return try {
            val registerGroup = injector.registerGroup
            val allChars = NAMED_REGISTERS + NUMBERED_REGISTERS + SPECIAL_REGISTERS
            allChars.mapNotNull { ch ->
                try {
                    val register: Register? = registerGroup.getRegister(ch)
                    if (register != null) {
                        val text = register.text ?: ""
                        if (text.isNotEmpty()) {
                            // Macros are stored in named registers (a-z) and typically
                            // contain control characters (ESC, CR) from command sequences.
                            // Yanked/deleted text is usually printable.
                            val looksLikeMacro = NAMED_REGISTERS.contains(ch) &&
                                text.any { it.isISOControl() }
                            val truncated = if (text.length > MAX_CONTENT_LENGTH) {
                                text.take(MAX_CONTENT_LENGTH) + "\u2026"
                            } else {
                                text
                            }
                            val typeStr = when (register.type.name) {
                                "LINE_WISE" -> "linewise"
                                "BLOCK_WISE" -> "blockwise"
                                else -> if (looksLikeMacro) "macro" else "charwise"
                            }
                            RegisterInfo(
                                name = ch,
                                content = truncated.replace("\n", "\u21B5").replace("\t", "\u21E5"),
                                type = typeStr,
                                isMacro = looksLikeMacro
                            )
                        } else null
                    } else null
                } catch (e: Exception) {
                    log.debug("Failed to read register '$ch': ${e.message}")
                    null
                }
            }
        } catch (e: Exception) {
            log.warn("Failed to access IdeaVim register group: ${e.message}")
            emptyList()
        }
    }
}
