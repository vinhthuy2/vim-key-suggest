package com.github.vimkeysuggest.ui

import com.github.vimkeysuggest.model.VimKeyNode
import com.github.vimkeysuggest.model.VimMode
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.ui.popup.JBPopup
import com.intellij.openapi.ui.popup.JBPopupFactory
import com.intellij.ui.awt.RelativePoint
import java.awt.Point
import javax.swing.SwingUtilities

/**
 * Manages the lifecycle of the Which-Key floating popup.
 * Shows a styled popup near the bottom of the active editor when a Vim key sequence starts,
 * updates on each keystroke, and hides when the sequence completes or is canceled.
 */
class WhichKeyPopup {

    private val log = Logger.getInstance(WhichKeyPopup::class.java)

    private var popup: JBPopup? = null
    private val panel = WhichKeyPopupPanel()

    /**
     * Show or update the popup with current suggestions.
     * If already visible, recreates the popup to resize properly.
     */
    fun showOrUpdate(editor: Editor, mode: VimMode, typedKeys: String, suggestions: List<VimKeyNode>) {
        panel.update(mode, typedKeys, suggestions)

        val currentPopup = popup
        if (currentPopup != null && !currentPopup.isDisposed) {
            // Update existing popup content and resize
            currentPopup.size = panel.preferredSize
            panel.revalidate()
            panel.repaint()
            return
        }

        // Create new popup
        val newPopup = JBPopupFactory.getInstance()
            .createComponentPopupBuilder(panel, null)
            .setFocusable(false)
            .setRequestFocus(false)
            .setCancelOnClickOutside(false) // don't dismiss on clicks — only programmatically
            .setCancelKeyEnabled(false) // don't dismiss on ESC — we handle it via onSequenceCanceled
            .setCancelOnWindowDeactivation(true)
            .setShowBorder(true)
            .setShowShadow(true)
            .createPopup()

        val point = getPopupLocation(editor)
        if (point != null) {
            log.info("WhichKey: showing popup at $point")
            newPopup.show(point)
            popup = newPopup
        } else {
            log.warn("WhichKey: could not compute popup location")
            newPopup.cancel()
        }
    }

    fun hide() {
        val p = popup
        if (p != null && !p.isDisposed) {
            p.cancel()
        }
        popup = null
    }

    fun isVisible(): Boolean {
        val p = popup
        return p != null && !p.isDisposed && p.isVisible
    }

    /**
     * Position the popup at the bottom-center of the editor's visible area.
     */
    private fun getPopupLocation(editor: Editor): RelativePoint? {
        val component = editor.contentComponent
        if (!component.isShowing) return null

        val visibleRect = component.visibleRect
        val popupSize = panel.preferredSize

        val x = visibleRect.x + (visibleRect.width - popupSize.width) / 2
        val y = visibleRect.y + visibleRect.height - popupSize.height - 20

        val pointInComponent = Point(
            x.coerceIn(visibleRect.x, visibleRect.x + visibleRect.width - popupSize.width),
            y.coerceAtLeast(visibleRect.y)
        )

        return RelativePoint(component, pointInComponent)
    }
}
