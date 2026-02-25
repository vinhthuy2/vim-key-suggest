package com.github.vimkeysuggest.ui

import com.github.vimkeysuggest.model.KeyCategory
import com.github.vimkeysuggest.model.VimKeyNode
import com.github.vimkeysuggest.service.VimKeySuggestService
import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowFactory
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBScrollPane
import com.intellij.util.ui.JBUI
import java.awt.BorderLayout
import java.awt.Font
import javax.swing.*
import javax.swing.table.AbstractTableModel
import javax.swing.table.DefaultTableCellRenderer

class VimKeySuggestToolWindowFactory : ToolWindowFactory, DumbAware {
    override fun createToolWindowContent(project: Project, toolWindow: ToolWindow) {
        val panel = VimKeySuggestPanel()
        val content = toolWindow.contentManager.factory.createContent(panel, "", false)
        toolWindow.contentManager.addContent(content)
    }
}

class VimKeySuggestPanel : JPanel(BorderLayout()) {

    private val modeLabel = JBLabel("NORMAL").apply {
        font = font.deriveFont(Font.BOLD, 14f)
        border = JBUI.Borders.empty(8)
    }

    private val typedKeysLabel = JBLabel("").apply {
        font = font.deriveFont(Font.PLAIN, 12f)
        border = JBUI.Borders.emptyLeft(8)
    }

    private val tableModel = SuggestionsTableModel()
    private val table = JTable(tableModel).apply {
        setShowGrid(false)
        intercellSpacing = JBUI.size(0, 0)
        rowHeight = JBUI.scale(24)
        tableHeader.reorderingAllowed = false

        // Key column — bold monospace
        columnModel.getColumn(0).apply {
            preferredWidth = JBUI.scale(60)
            maxWidth = JBUI.scale(80)
            cellRenderer = object : DefaultTableCellRenderer() {
                init {
                    font = Font(Font.MONOSPACED, Font.BOLD, 13)
                }
            }
        }
        // Category column
        columnModel.getColumn(1).apply {
            preferredWidth = JBUI.scale(80)
            maxWidth = JBUI.scale(100)
        }
        // Description column
        columnModel.getColumn(2).apply {
            preferredWidth = JBUI.scale(200)
        }
    }

    private val listener: () -> Unit = { updatePanel() }

    init {
        val headerPanel = JPanel(BorderLayout()).apply {
            add(modeLabel, BorderLayout.WEST)
            add(typedKeysLabel, BorderLayout.CENTER)
        }
        add(headerPanel, BorderLayout.NORTH)
        add(JBScrollPane(table), BorderLayout.CENTER)

        VimKeySuggestService.getInstance().addListener(listener)
        updatePanel()
    }

    private fun updatePanel() {
        SwingUtilities.invokeLater {
            val service = VimKeySuggestService.getInstance()
            modeLabel.text = service.getCurrentMode().displayName

            val typed = service.getTypedKeysDisplay()
            typedKeysLabel.text = if (typed.isNotEmpty()) "Typed: $typed" else ""

            val suggestions = service.getCurrentSuggestions()
            tableModel.updateSuggestions(suggestions)
        }
    }
}

class SuggestionsTableModel : AbstractTableModel() {

    private var suggestions: List<VimKeyNode> = emptyList()
    private val columns = arrayOf("Key", "Category", "Description")

    fun updateSuggestions(newSuggestions: List<VimKeyNode>) {
        // Sort: operators first, then motions, then text objects, then others
        suggestions = newSuggestions.sortedWith(
            compareBy<VimKeyNode> { categoryOrder(it.category) }.thenBy { it.key }
        )
        fireTableDataChanged()
    }

    private fun categoryOrder(category: KeyCategory): Int = when (category) {
        KeyCategory.OPERATOR -> 0
        KeyCategory.MOTION -> 1
        KeyCategory.TEXT_OBJECT -> 2
        KeyCategory.SEARCH -> 3
        KeyCategory.SCROLL -> 4
        KeyCategory.FOLD -> 5
        KeyCategory.MARK -> 6
        KeyCategory.WINDOW -> 7
        KeyCategory.OTHER -> 8
    }

    override fun getRowCount(): Int = suggestions.size
    override fun getColumnCount(): Int = columns.size
    override fun getColumnName(column: Int): String = columns[column]

    override fun getValueAt(rowIndex: Int, columnIndex: Int): Any {
        val node = suggestions[rowIndex]
        return when (columnIndex) {
            0 -> node.key
            1 -> node.category.displayName
            2 -> node.description
            else -> ""
        }
    }
}
