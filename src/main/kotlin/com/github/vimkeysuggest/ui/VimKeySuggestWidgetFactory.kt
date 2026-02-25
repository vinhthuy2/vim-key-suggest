package com.github.vimkeysuggest.ui

import com.github.vimkeysuggest.service.VimKeySuggestService
import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.StatusBar
import com.intellij.openapi.wm.StatusBarWidget
import com.intellij.openapi.wm.StatusBarWidgetFactory
import java.awt.Component

class VimKeySuggestWidgetFactory : StatusBarWidgetFactory {
    override fun getId(): String = "VimKeySuggestWidget"
    override fun getDisplayName(): String = "Vim Key Suggest"
    override fun isAvailable(project: Project): Boolean = true
    override fun createWidget(project: Project): StatusBarWidget = VimKeySuggestWidget()
}

class VimKeySuggestWidget : StatusBarWidget, StatusBarWidget.TextPresentation {

    private var statusBar: StatusBar? = null
    private val listener: () -> Unit = { updateWidget() }

    override fun ID(): String = "VimKeySuggestWidget"

    override fun getPresentation(): StatusBarWidget.WidgetPresentation = this

    override fun install(statusBar: StatusBar) {
        this.statusBar = statusBar
        VimKeySuggestService.getInstance().addListener(listener)
    }

    override fun dispose() {
        VimKeySuggestService.getInstance().removeListener(listener)
        statusBar = null
    }

    private fun updateWidget() {
        statusBar?.updateWidget(ID())
    }

    override fun getText(): String {
        val service = VimKeySuggestService.getInstance()
        val mode = service.getCurrentMode()
        val typed = service.getTypedKeysDisplay()
        val suggestions = service.getCurrentSuggestions()

        val prefix = if (typed.isNotEmpty()) "[$typed] " else ""

        // Show top 5 suggestions in compact form
        val suggestText = suggestions
            .take(5)
            .joinToString("  ") { "${it.key}:${it.description}" }

        return if (suggestText.isEmpty()) {
            "${mode.displayName}"
        } else {
            "${mode.displayName} ${prefix}${suggestText}"
        }
    }

    override fun getTooltipText(): String = "Vim Key Suggestions"

    override fun getAlignment(): Float = Component.LEFT_ALIGNMENT
}
