package com.github.vimkeysuggest.ui

import com.github.vimkeysuggest.model.CommandRecord
import com.github.vimkeysuggest.model.KeyCategory
import com.github.vimkeysuggest.model.VimKeyNode
import com.github.vimkeysuggest.service.CommandHistoryService
import com.github.vimkeysuggest.service.VimKeySuggestService
import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowFactory
import com.intellij.ui.SearchTextField
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBScrollPane
import com.intellij.util.ui.JBUI
import java.awt.BorderLayout
import java.awt.Font
import java.text.SimpleDateFormat
import java.util.*
import javax.swing.*
import javax.swing.event.DocumentEvent
import javax.swing.event.DocumentListener
import javax.swing.table.AbstractTableModel
import javax.swing.table.DefaultTableCellRenderer

class VimKeySuggestToolWindowFactory : ToolWindowFactory, DumbAware {
    override fun createToolWindowContent(project: Project, toolWindow: ToolWindow) {
        val suggestPanel = VimKeySuggestPanel()

        val contentManager = toolWindow.contentManager
        val suggestContent = contentManager.factory.createContent(suggestPanel, "Keys", false)
        contentManager.addContent(suggestContent)

        // TODO: Re-enable when canceled sequence detection is fixed
        // val recentPanel = RecentCommandsPanel()
        // val recentContent = contentManager.factory.createContent(recentPanel, "Recent", false)
        // contentManager.addContent(recentContent)
    }
}

// ─── Keys Tab ───────────────────────────────────────────────────────────────

class VimKeySuggestPanel : JPanel(BorderLayout()) {

    private val modeLabel = JBLabel("NORMAL").apply {
        font = font.deriveFont(Font.BOLD, 14f)
        border = JBUI.Borders.empty(8)
    }

    private val typedKeysLabel = JBLabel("").apply {
        font = font.deriveFont(Font.PLAIN, 12f)
        border = JBUI.Borders.emptyLeft(8)
    }

    private val searchField = SearchTextField(false).apply {
        textEditor.emptyText.text = "Filter keys or descriptions…"
    }

    private var searchQuery: String = ""
    private val tableModel = SuggestionsTableModel()
    private val table = JTable(tableModel).apply {
        setShowGrid(false)
        intercellSpacing = JBUI.size(0, 0)
        rowHeight = JBUI.scale(24)
        tableHeader.reorderingAllowed = false

        columnModel.getColumn(0).apply {
            preferredWidth = JBUI.scale(60)
            maxWidth = JBUI.scale(80)
            cellRenderer = object : DefaultTableCellRenderer() {
                init {
                    font = Font(Font.MONOSPACED, Font.BOLD, 13)
                }
            }
        }
        columnModel.getColumn(1).apply {
            preferredWidth = JBUI.scale(80)
            maxWidth = JBUI.scale(100)
        }
        columnModel.getColumn(2).apply {
            preferredWidth = JBUI.scale(200)
        }
    }

    private val serviceListener: () -> Unit = { updatePanel() }

    init {
        val headerPanel = JPanel(BorderLayout()).apply {
            add(modeLabel, BorderLayout.WEST)
            add(typedKeysLabel, BorderLayout.CENTER)
        }

        val topPanel = JPanel(BorderLayout()).apply {
            add(headerPanel, BorderLayout.NORTH)
            add(searchField, BorderLayout.SOUTH)
        }

        add(topPanel, BorderLayout.NORTH)
        add(JBScrollPane(table), BorderLayout.CENTER)

        searchField.addDocumentListener(object : DocumentListener {
            override fun insertUpdate(e: DocumentEvent?) = onSearchChanged()
            override fun removeUpdate(e: DocumentEvent?) = onSearchChanged()
            override fun changedUpdate(e: DocumentEvent?) = onSearchChanged()
        })

        VimKeySuggestService.getInstance().addListener(serviceListener)
        updatePanel()
    }

    private fun onSearchChanged() {
        searchQuery = searchField.text.trim().lowercase()
        updatePanel()
    }

    private fun updatePanel() {
        SwingUtilities.invokeLater {
            val service = VimKeySuggestService.getInstance()
            modeLabel.text = service.getCurrentMode().displayName

            val typed = service.getTypedKeysDisplay()
            typedKeysLabel.text = if (typed.isNotEmpty()) "Typed: $typed" else ""

            var suggestions = service.getCurrentSuggestions()

            if (searchQuery.isNotEmpty()) {
                suggestions = suggestions.filter { node ->
                    node.key.lowercase().contains(searchQuery) ||
                    node.description.lowercase().contains(searchQuery) ||
                    node.category.displayName.lowercase().contains(searchQuery)
                }
            }

            tableModel.updateSuggestions(suggestions)
        }
    }
}

// ─── Recent Commands Tab ────────────────────────────────────────────────────

class RecentCommandsPanel : JPanel(BorderLayout()) {

    private val tableModel = RecentCommandsTableModel()
    private val table = JTable(tableModel).apply {
        setShowGrid(false)
        intercellSpacing = JBUI.size(0, 0)
        rowHeight = JBUI.scale(24)
        tableHeader.reorderingAllowed = false

        // Keys column — monospace
        columnModel.getColumn(0).apply {
            preferredWidth = JBUI.scale(100)
            maxWidth = JBUI.scale(150)
            cellRenderer = object : DefaultTableCellRenderer() {
                init {
                    font = Font(Font.MONOSPACED, Font.BOLD, 13)
                }
            }
        }
        // Mode column
        columnModel.getColumn(1).apply {
            preferredWidth = JBUI.scale(70)
            maxWidth = JBUI.scale(90)
        }
        // Time column
        columnModel.getColumn(2).apply {
            preferredWidth = JBUI.scale(70)
            maxWidth = JBUI.scale(90)
        }
    }

    private val clearButton = JButton("Clear").apply {
        addActionListener {
            CommandHistoryService.getInstance().clearHistory()
        }
    }

    private val historyListener: () -> Unit = { updatePanel() }

    init {
        val headerPanel = JPanel(BorderLayout()).apply {
            add(JBLabel("Recent Commands").apply {
                font = font.deriveFont(Font.BOLD, 14f)
                border = JBUI.Borders.empty(8)
            }, BorderLayout.WEST)
            add(clearButton, BorderLayout.EAST)
        }

        add(headerPanel, BorderLayout.NORTH)
        add(JBScrollPane(table), BorderLayout.CENTER)

        CommandHistoryService.getInstance().addListener(historyListener)
        updatePanel()
    }

    private fun updatePanel() {
        SwingUtilities.invokeLater {
            val history = CommandHistoryService.getInstance().getHistory()
            tableModel.updateHistory(history)
        }
    }
}

// ─── Table Models ───────────────────────────────────────────────────────────

class SuggestionsTableModel : AbstractTableModel() {

    private var suggestions: List<VimKeyNode> = emptyList()
    private val columns = arrayOf("Key", "Category", "Description")

    fun updateSuggestions(newSuggestions: List<VimKeyNode>) {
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

class RecentCommandsTableModel : AbstractTableModel() {

    private var history: List<CommandRecord> = emptyList()
    private val columns = arrayOf("Keys", "Mode", "Time")
    private val timeFormat = SimpleDateFormat("HH:mm:ss")

    fun updateHistory(newHistory: List<CommandRecord>) {
        history = newHistory
        fireTableDataChanged()
    }

    override fun getRowCount(): Int = history.size
    override fun getColumnCount(): Int = columns.size
    override fun getColumnName(column: Int): String = columns[column]

    override fun getValueAt(rowIndex: Int, columnIndex: Int): Any {
        val record = history[rowIndex]
        return when (columnIndex) {
            0 -> record.keys
            1 -> record.mode.displayName
            2 -> timeFormat.format(Date(record.timestamp))
            else -> ""
        }
    }
}
