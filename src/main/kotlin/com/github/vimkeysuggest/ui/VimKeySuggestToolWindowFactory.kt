package com.github.vimkeysuggest.ui

import com.github.vimkeysuggest.model.CommandRecord
import com.github.vimkeysuggest.model.KeyCategory
import com.github.vimkeysuggest.model.VimKeyNode
import com.github.vimkeysuggest.model.VimMode
import com.github.vimkeysuggest.service.CommandHistoryService
import com.github.vimkeysuggest.service.RegisterInfo
import com.github.vimkeysuggest.service.RegisterService
import com.github.vimkeysuggest.service.VimKeySuggestService
import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowFactory
import com.intellij.ui.JBColor
import com.intellij.ui.SearchTextField
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBScrollPane
import com.intellij.util.ui.JBUI
import java.awt.*
import java.text.SimpleDateFormat
import java.util.*
import javax.swing.*
import javax.swing.event.DocumentEvent
import javax.swing.event.DocumentListener
import javax.swing.table.AbstractTableModel
import javax.swing.table.DefaultTableCellRenderer
import javax.swing.table.TableCellRenderer

class VimKeySuggestToolWindowFactory : ToolWindowFactory, DumbAware {
    override fun createToolWindowContent(project: Project, toolWindow: ToolWindow) {
        val suggestPanel = VimKeySuggestPanel()

        val contentManager = toolWindow.contentManager
        val suggestContent = contentManager.factory.createContent(suggestPanel, "Keys", false)
        contentManager.addContent(suggestContent)
    }
}

// ─── Keys Tab ───────────────────────────────────────────────────────────────

class VimKeySuggestPanel : JPanel(BorderLayout()) {

    private val modeLabel = ModeHeaderLabel()
    private val typedKeysLabel = JBLabel("").apply {
        font = Font(Font.MONOSPACED, Font.BOLD, JBUI.scale(13))
        border = JBUI.Borders.emptyLeft(8)
    }

    private val searchField = SearchTextField(false).apply {
        textEditor.emptyText.text = "Filter keys or descriptions…"
    }

    private var searchQuery: String = ""
    private val tableModel = SuggestionsTableModel()
    private val table = JTable(tableModel).apply {
        setShowGrid(false)
        intercellSpacing = JBUI.size(0, 2)
        rowHeight = JBUI.scale(32)
        tableHeader.reorderingAllowed = false

        // Key column — custom badge renderer
        columnModel.getColumn(0).apply {
            preferredWidth = JBUI.scale(70)
            maxWidth = JBUI.scale(90)
            cellRenderer = KeyBadgeCellRenderer()
        }
        // Category column — colored pill renderer
        columnModel.getColumn(1).apply {
            preferredWidth = JBUI.scale(90)
            maxWidth = JBUI.scale(110)
            cellRenderer = CategoryPillCellRenderer()
        }
        // Description column
        columnModel.getColumn(2).apply {
            preferredWidth = JBUI.scale(200)
            cellRenderer = DescriptionCellRenderer()
        }
    }

    // ─── Suggestions collapsible section ─────────────────────────────────
    private var suggestionsExpanded = true
    private val suggestionsToggle = JBLabel("\u25BE Suggestions").apply {
        font = Font(Font.SANS_SERIF, Font.BOLD, JBUI.scale(12))
        border = JBUI.Borders.empty(6, 8)
        cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
    }
    private val suggestionsContent = JBScrollPane(table)

    // ─── Registers section ────────────────────────────────────────────────
    private var registersExpanded = false
    private val registersToggle = JBLabel("\u25B8 Registers").apply {
        font = Font(Font.SANS_SERIF, Font.BOLD, JBUI.scale(12))
        border = JBUI.Borders.empty(6, 8)
        cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
    }
    private val registersTableModel = RegistersTableModel()
    private val registersTable = JTable(registersTableModel).apply {
        setShowGrid(false)
        intercellSpacing = JBUI.size(0, 2)
        rowHeight = JBUI.scale(28)
        tableHeader.reorderingAllowed = false

        columnModel.getColumn(0).apply {
            preferredWidth = JBUI.scale(60)
            maxWidth = JBUI.scale(70)
            cellRenderer = KeyBadgeCellRenderer()
        }
        columnModel.getColumn(1).apply {
            preferredWidth = JBUI.scale(70)
            maxWidth = JBUI.scale(90)
            cellRenderer = RegisterTypePillRenderer()
        }
        columnModel.getColumn(2).apply {
            preferredWidth = JBUI.scale(200)
            cellRenderer = DescriptionCellRenderer()
        }
    }
    private val registersContent = JPanel(BorderLayout()).apply {
        val scrollPane = JBScrollPane(registersTable).apply {
            preferredSize = Dimension(0, JBUI.scale(150))
        }
        add(scrollPane, BorderLayout.CENTER)
        isVisible = false
    }

    private val serviceListener: () -> Unit = { updatePanel() }
    private val registerListener: () -> Unit = { updateRegisters() }

    init {
        val headerPanel = JPanel(BorderLayout()).apply {
            border = JBUI.Borders.empty(6, 8)
            add(modeLabel, BorderLayout.WEST)
            add(typedKeysLabel, BorderLayout.CENTER)
        }

        val topPanel = JPanel(BorderLayout()).apply {
            add(headerPanel, BorderLayout.NORTH)
            add(searchField, BorderLayout.SOUTH)
        }

        // Suggestions collapsible section
        val suggestionsPanel = JPanel(BorderLayout()).apply {
            add(suggestionsToggle, BorderLayout.NORTH)
            add(suggestionsContent, BorderLayout.CENTER)
        }

        // Registers collapsible section
        val registersPanel = JPanel(BorderLayout()).apply {
            add(registersToggle, BorderLayout.NORTH)
            add(registersContent, BorderLayout.CENTER)
        }

        // Main layout: split pane gives suggestions 50% height when expanded
        val splitPane = JSplitPane(JSplitPane.VERTICAL_SPLIT, suggestionsPanel, registersPanel).apply {
            resizeWeight = 0.5
            isContinuousLayout = true
            border = null
            dividerSize = JBUI.scale(4)
        }

        add(topPanel, BorderLayout.NORTH)
        add(splitPane, BorderLayout.CENTER)

        // When suggestions collapse, give all space to registers and vice versa
        fun updateSplitWeights() {
            when {
                suggestionsExpanded && registersExpanded -> {
                    splitPane.resizeWeight = 0.5
                    splitPane.setDividerLocation(0.5)
                }
                suggestionsExpanded && !registersExpanded -> {
                    splitPane.resizeWeight = 1.0
                    splitPane.dividerLocation = splitPane.height - splitPane.dividerSize - registersToggle.preferredSize.height
                }
                !suggestionsExpanded && registersExpanded -> {
                    splitPane.resizeWeight = 0.0
                    splitPane.dividerLocation = suggestionsToggle.preferredSize.height
                }
                else -> {
                    splitPane.resizeWeight = 0.5
                    splitPane.dividerLocation = suggestionsToggle.preferredSize.height
                }
            }
        }

        suggestionsToggle.addMouseListener(object : java.awt.event.MouseAdapter() {
            override fun mouseClicked(e: java.awt.event.MouseEvent?) {
                suggestionsExpanded = !suggestionsExpanded
                suggestionsToggle.text = if (suggestionsExpanded) "\u25BE Suggestions" else "\u25B8 Suggestions"
                suggestionsContent.isVisible = suggestionsExpanded
                revalidate()
                SwingUtilities.invokeLater { updateSplitWeights() }
            }
        })
        registersToggle.addMouseListener(object : java.awt.event.MouseAdapter() {
            override fun mouseClicked(e: java.awt.event.MouseEvent?) {
                registersExpanded = !registersExpanded
                registersToggle.text = if (registersExpanded) "\u25BE Registers" else "\u25B8 Registers"
                registersContent.isVisible = registersExpanded
                if (registersExpanded) updateRegisters()
                revalidate()
                SwingUtilities.invokeLater { updateSplitWeights() }
            }
        })

        searchField.addDocumentListener(object : DocumentListener {
            override fun insertUpdate(e: DocumentEvent?) = onSearchChanged()
            override fun removeUpdate(e: DocumentEvent?) = onSearchChanged()
            override fun changedUpdate(e: DocumentEvent?) = onSearchChanged()
        })

        VimKeySuggestService.getInstance().addListener(serviceListener)
        RegisterService.getInstance().addListener(registerListener)
        updatePanel()
    }

    private fun updateRegisters() {
        SwingUtilities.invokeLater {
            if (registersExpanded) {
                val registers = RegisterService.getInstance().getRegisters()
                registersTableModel.updateRegisters(registers)
            }
        }
    }

    private fun onSearchChanged() {
        searchQuery = searchField.text.trim().lowercase()
        updatePanel()
    }

    private fun updatePanel() {
        SwingUtilities.invokeLater {
            val service = VimKeySuggestService.getInstance()
            modeLabel.setMode(service.getCurrentMode())

            val typed = service.getTypedKeysDisplay()
            typedKeysLabel.text = if (typed.isNotEmpty()) "\u25B8 $typed" else ""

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

// ─── Mode Header — colored pill ─────────────────────────────────────────────

private class ModeHeaderLabel : JPanel() {
    private var mode: VimMode = VimMode.NORMAL
    private val pillFont = Font(Font.SANS_SERIF, Font.BOLD, JBUI.scale(11))

    init {
        isOpaque = false
        preferredSize = Dimension(JBUI.scale(90), JBUI.scale(24))
    }

    fun setMode(newMode: VimMode) {
        mode = newMode
        repaint()
    }

    override fun paintComponent(g: Graphics) {
        super.paintComponent(g)
        val g2 = g.create() as Graphics2D
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)

        g2.font = pillFont
        val fm = g2.fontMetrics
        val text = mode.displayName
        val pillW = fm.stringWidth(text) + JBUI.scale(14)
        val pillH = JBUI.scale(20)
        val y = (height - pillH) / 2

        g2.color = modeColor(mode)
        g2.fillRoundRect(0, y, pillW, pillH, JBUI.scale(6), JBUI.scale(6))
        g2.color = Color.WHITE
        g2.drawString(text, JBUI.scale(7), y + fm.ascent + (pillH - fm.height) / 2)

        g2.dispose()
    }

    private fun modeColor(mode: VimMode): Color = when (mode) {
        VimMode.NORMAL -> JBColor(Color(0x42, 0x85, 0xF4), Color(0x5C, 0x9C, 0xE6))
        VimMode.INSERT -> JBColor(Color(0x4C, 0xAF, 0x50), Color(0x6A, 0xAF, 0x6E))
        VimMode.VISUAL, VimMode.VISUAL_LINE, VimMode.VISUAL_BLOCK ->
            JBColor(Color(0xFF, 0x98, 0x00), Color(0xCC, 0x8F, 0x40))
        VimMode.OPERATOR_PENDING -> JBColor(Color(0x9C, 0x27, 0xB0), Color(0xB0, 0x70, 0xC0))
        VimMode.REPLACE -> JBColor(Color(0xF4, 0x43, 0x36), Color(0xE0, 0x60, 0x60))
        VimMode.COMMAND_LINE -> JBColor(Color(0x60, 0x7D, 0x8B), Color(0x7A, 0x9B, 0xA8))
    }
}

// ─── Key Badge Cell Renderer ────────────────────────────────────────────────

private val KEY_BADGE_BG = JBColor(Color(0xE8, 0xE8, 0xE8), Color(0x46, 0x46, 0x48))
private val KEY_BADGE_BORDER = JBColor(Color(0xC0, 0xC0, 0xC0), Color(0x65, 0x66, 0x67))

private class KeyBadgeCellRenderer : JPanel(), TableCellRenderer {

    private var keyText: String = ""
    private val keyFont = Font(Font.MONOSPACED, Font.BOLD, JBUI.scale(12))

    init {
        isOpaque = false
    }

    override fun getTableCellRendererComponent(
        table: JTable, value: Any?, isSelected: Boolean, hasFocus: Boolean, row: Int, column: Int
    ): Component {
        keyText = value?.toString() ?: ""
        if (isSelected) {
            background = table.selectionBackground
        }
        return this
    }

    override fun paintComponent(g: Graphics) {
        super.paintComponent(g)
        if (keyText.isEmpty()) return

        val g2 = g.create() as Graphics2D
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB)

        g2.font = keyFont
        val fm = g2.fontMetrics
        val textW = fm.stringWidth(keyText)
        val badgeW = textW + JBUI.scale(14)
        val badgeH = JBUI.scale(22)
        val x = JBUI.scale(6)
        val y = (height - badgeH) / 2
        val r = JBUI.scale(5)

        g2.color = KEY_BADGE_BG
        g2.fillRoundRect(x, y, badgeW, badgeH, r, r)
        g2.color = KEY_BADGE_BORDER
        g2.drawRoundRect(x, y, badgeW, badgeH, r, r)
        g2.color = foreground
        g2.drawString(keyText, x + JBUI.scale(7), y + fm.ascent + (badgeH - fm.height) / 2)

        g2.dispose()
    }
}

// ─── Category Pill Cell Renderer ────────────────────────────────────────────

private class CategoryPillCellRenderer : JPanel(), TableCellRenderer {

    private var categoryText: String = ""
    private var categoryColor: Color = Color.GRAY
    private val pillFont = Font(Font.SANS_SERIF, Font.BOLD, JBUI.scale(10))

    init {
        isOpaque = false
    }

    override fun getTableCellRendererComponent(
        table: JTable, value: Any?, isSelected: Boolean, hasFocus: Boolean, row: Int, column: Int
    ): Component {
        categoryText = value?.toString() ?: ""
        categoryColor = colorForCategoryName(categoryText)
        return this
    }

    override fun paintComponent(g: Graphics) {
        super.paintComponent(g)
        if (categoryText.isEmpty()) return

        val g2 = g.create() as Graphics2D
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB)

        g2.font = pillFont
        val fm = g2.fontMetrics
        val textW = fm.stringWidth(categoryText)
        val pillW = textW + JBUI.scale(12)
        val pillH = JBUI.scale(18)
        val x = JBUI.scale(4)
        val y = (height - pillH) / 2
        val r = JBUI.scale(9)

        // Semi-transparent background
        g2.color = Color(categoryColor.red, categoryColor.green, categoryColor.blue, 30)
        g2.fillRoundRect(x, y, pillW, pillH, r, r)
        // Text in category color
        g2.color = categoryColor
        g2.drawString(categoryText, x + JBUI.scale(6), y + fm.ascent + (pillH - fm.height) / 2)

        g2.dispose()
    }

    private fun colorForCategoryName(name: String): Color = when (name) {
        "Operator" -> CategoryColors.OPERATOR
        "Motion" -> CategoryColors.MOTION
        "Search" -> CategoryColors.SEARCH
        "Text Object" -> CategoryColors.TEXT_OBJECT
        "Scroll" -> CategoryColors.SCROLL
        "Mark" -> CategoryColors.MARK
        "Fold" -> CategoryColors.FOLD
        "Window" -> CategoryColors.WINDOW
        else -> CategoryColors.OTHER
    }
}

// ─── Description Cell Renderer ──────────────────────────────────────────────

private class DescriptionCellRenderer : DefaultTableCellRenderer() {
    init {
        border = JBUI.Borders.emptyLeft(4)
    }

    override fun getTableCellRendererComponent(
        table: JTable, value: Any?, isSelected: Boolean, hasFocus: Boolean, row: Int, column: Int
    ): Component {
        val c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column)
        foreground = if (isSelected) table.selectionForeground
                     else JBColor(Color(0x44, 0x44, 0x44), Color(0xBB, 0xBB, 0xBB))
        return c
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

        columnModel.getColumn(0).apply {
            preferredWidth = JBUI.scale(100)
            maxWidth = JBUI.scale(150)
            cellRenderer = object : DefaultTableCellRenderer() {
                init {
                    font = Font(Font.MONOSPACED, Font.BOLD, 13)
                }
            }
        }
        columnModel.getColumn(1).apply {
            preferredWidth = JBUI.scale(70)
            maxWidth = JBUI.scale(90)
        }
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

/** Table model for the registers viewer. Columns: register name badge, type pill, content preview. */
class RegistersTableModel : AbstractTableModel() {

    private var registers: List<RegisterInfo> = emptyList()
    private val columns = arrayOf("Reg", "Type", "Content")

    fun updateRegisters(newRegisters: List<RegisterInfo>) {
        registers = newRegisters
        fireTableDataChanged()
    }

    override fun getRowCount(): Int = registers.size
    override fun getColumnCount(): Int = columns.size
    override fun getColumnName(column: Int): String = columns[column]

    override fun getValueAt(rowIndex: Int, columnIndex: Int): Any {
        val reg = registers[rowIndex]
        return when (columnIndex) {
            0 -> "\"${reg.name}"
            1 -> reg.type
            2 -> reg.content
            else -> ""
        }
    }
}

// ─── Register Type Pill Renderer ─────────────────────────────────────────────
// Color-coded pill for register selection type: macro (pink), charwise (blue),
// linewise (green), blockwise (orange).

private val MACRO_COLOR = JBColor(Color(0xE9, 0x1E, 0x63), Color(0xE0, 0x60, 0x80))
private val CHARWISE_COLOR = JBColor(Color(0x42, 0x85, 0xF4), Color(0x5C, 0x9C, 0xE6))
private val LINEWISE_COLOR = JBColor(Color(0x4C, 0xAF, 0x50), Color(0x6A, 0xAF, 0x6E))
private val BLOCKWISE_COLOR = JBColor(Color(0xFF, 0x98, 0x00), Color(0xCC, 0x8F, 0x40))

private class RegisterTypePillRenderer : JPanel(), TableCellRenderer {

    private var typeText: String = ""
    private var pillColor: Color = Color.GRAY
    private val pillFont = Font(Font.SANS_SERIF, Font.BOLD, JBUI.scale(10))

    init {
        isOpaque = false
    }

    override fun getTableCellRendererComponent(
        table: JTable, value: Any?, isSelected: Boolean, hasFocus: Boolean, row: Int, column: Int
    ): Component {
        typeText = value?.toString() ?: ""
        pillColor = when (typeText) {
            "macro" -> MACRO_COLOR
            "linewise" -> LINEWISE_COLOR
            "blockwise" -> BLOCKWISE_COLOR
            else -> CHARWISE_COLOR
        }
        return this
    }

    override fun paintComponent(g: Graphics) {
        super.paintComponent(g)
        if (typeText.isEmpty()) return

        val g2 = g.create() as Graphics2D
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB)

        g2.font = pillFont
        val fm = g2.fontMetrics
        val textW = fm.stringWidth(typeText)
        val pillW = textW + JBUI.scale(12)
        val pillH = JBUI.scale(18)
        val x = JBUI.scale(4)
        val y = (height - pillH) / 2
        val r = JBUI.scale(9)

        g2.color = Color(pillColor.red, pillColor.green, pillColor.blue, 30)
        g2.fillRoundRect(x, y, pillW, pillH, r, r)
        g2.color = pillColor
        g2.drawString(typeText, x + JBUI.scale(6), y + fm.ascent + (pillH - fm.height) / 2)

        g2.dispose()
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
