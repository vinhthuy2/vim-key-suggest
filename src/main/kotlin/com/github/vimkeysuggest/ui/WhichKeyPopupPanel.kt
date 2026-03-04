package com.github.vimkeysuggest.ui

import com.github.vimkeysuggest.model.KeyCategory
import com.github.vimkeysuggest.model.VimKeyNode
import com.github.vimkeysuggest.model.VimMode
import com.intellij.ui.JBColor
import com.intellij.util.ui.JBUI
import java.awt.*
import javax.swing.JPanel

/**
 * Theme-aware color mappings for key categories.
 */
object CategoryColors {
    val OPERATOR = JBColor(Color(0x21, 0x96, 0xF3), Color(0x5C, 0x9C, 0xE6))
    val MOTION = JBColor(Color(0x4C, 0xAF, 0x50), Color(0x6A, 0xAF, 0x6E))
    val SEARCH = JBColor(Color(0xFF, 0x98, 0x00), Color(0xCC, 0x8F, 0x40))
    val TEXT_OBJECT = JBColor(Color(0x9C, 0x27, 0xB0), Color(0xB0, 0x70, 0xC0))
    val SCROLL = JBColor(Color(0x60, 0x7D, 0x8B), Color(0x7A, 0x9B, 0xA8))
    val MARK = JBColor(Color(0x79, 0x55, 0x48), Color(0xA0, 0x70, 0x60))
    val FOLD = JBColor(Color(0x60, 0x7D, 0x8B), Color(0x7A, 0x9B, 0xA8))
    val WINDOW = JBColor(Color(0x00, 0x96, 0x88), Color(0x4D, 0xB6, 0xAC))
    val OTHER = JBColor(Color(0x9E, 0x9E, 0x9E), Color(0x80, 0x80, 0x80))

    fun forCategory(category: KeyCategory): Color = when (category) {
        KeyCategory.OPERATOR -> OPERATOR
        KeyCategory.MOTION -> MOTION
        KeyCategory.SEARCH -> SEARCH
        KeyCategory.TEXT_OBJECT -> TEXT_OBJECT
        KeyCategory.SCROLL -> SCROLL
        KeyCategory.MARK -> MARK
        KeyCategory.FOLD -> FOLD
        KeyCategory.WINDOW -> WINDOW
        KeyCategory.OTHER -> OTHER
    }
}

private val KEY_BADGE_BG = JBColor(Color(0xE8, 0xE8, 0xE8), Color(0x46, 0x46, 0x48))
private val KEY_BADGE_BORDER = JBColor(Color(0xC0, 0xC0, 0xC0), Color(0x65, 0x66, 0x67))
private val HEADER_BG = JBColor(Color(0xF5, 0xF5, 0xF5), Color(0x3C, 0x3F, 0x41))
private val SEPARATOR = JBColor(Color(0xE0, 0xE0, 0xE0), Color(0x50, 0x50, 0x52))

/**
 * Custom JPanel that renders Vim key suggestions as a grid of styled key badges,
 * grouped by category. Used inside the Which-Key floating popup.
 */
class WhichKeyPopupPanel : JPanel() {

    private var mode: VimMode = VimMode.NORMAL
    private var typedKeys: String = ""
    private var suggestions: List<VimKeyNode> = emptyList()

    private val keyFont = Font(Font.MONOSPACED, Font.BOLD, JBUI.scale(12))
    private val descFont = Font(Font.SANS_SERIF, Font.PLAIN, JBUI.scale(11))
    private val headerFont = Font(Font.SANS_SERIF, Font.BOLD, JBUI.scale(11))
    private val modeFont = Font(Font.SANS_SERIF, Font.BOLD, JBUI.scale(12))

    private val badgeHeight = JBUI.scale(22)
    private val badgeVPad = JBUI.scale(3)
    private val badgeHPad = JBUI.scale(7)
    private val entryGapX = JBUI.scale(16)
    private val entryGapY = JBUI.scale(4)
    private val sectionGap = JBUI.scale(10)
    private val margin = JBUI.scale(10)
    private val headerHeight = JBUI.scale(32)
    private val categoryHeaderHeight = JBUI.scale(22)
    private val columns = 3

    init {
        isOpaque = true
    }

    fun update(mode: VimMode, typedKeys: String, suggestions: List<VimKeyNode>) {
        this.mode = mode
        this.typedKeys = typedKeys
        this.suggestions = suggestions.sortedWith(
            compareBy<VimKeyNode> { categoryOrder(it.category) }.thenBy { it.key }
        )
        revalidate()
        repaint()
    }

    override fun getPreferredSize(): Dimension {
        if (suggestions.isEmpty()) {
            return Dimension(JBUI.scale(300), headerHeight + margin * 2)
        }
        val grouped = suggestions.groupBy { it.category }
            .toSortedMap(compareBy { categoryOrder(it) })

        var totalHeight = margin + headerHeight + JBUI.scale(4) // top margin + header + gap
        for ((_, nodes) in grouped) {
            totalHeight += categoryHeaderHeight
            val rows = (nodes.size + columns - 1) / columns
            totalHeight += rows * (badgeHeight + entryGapY)
            totalHeight += sectionGap
        }
        totalHeight += margin

        val panelWidth = JBUI.scale(420)
        return Dimension(panelWidth, totalHeight)
    }

    override fun paintComponent(g: Graphics) {
        super.paintComponent(g)
        val g2 = g.create() as Graphics2D
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB)

        // Background
        g2.color = background
        g2.fillRect(0, 0, width, height)

        // Header bar
        g2.color = HEADER_BG
        g2.fillRect(0, 0, width, headerHeight)

        // Mode pill
        g2.font = modeFont
        val modeText = mode.displayName
        val modeFm = g2.fontMetrics
        val modePillW = modeFm.stringWidth(modeText) + JBUI.scale(14)
        val modePillH = JBUI.scale(20)
        val modePillX = margin
        val modePillY = (headerHeight - modePillH) / 2
        g2.color = modeColor(mode)
        g2.fillRoundRect(modePillX, modePillY, modePillW, modePillH, JBUI.scale(6), JBUI.scale(6))
        g2.color = Color.WHITE
        g2.drawString(modeText, modePillX + JBUI.scale(7), modePillY + modeFm.ascent + (modePillH - modeFm.height) / 2)

        // Typed keys
        if (typedKeys.isNotEmpty()) {
            g2.font = Font(Font.MONOSPACED, Font.BOLD, JBUI.scale(13))
            g2.color = foreground
            val arrowX = modePillX + modePillW + JBUI.scale(8)
            val fm = g2.fontMetrics
            g2.drawString("\u25B8 $typedKeys", arrowX, (headerHeight + fm.ascent - fm.descent) / 2)
        }

        // Separator line
        g2.color = SEPARATOR
        g2.fillRect(0, headerHeight, width, 1)

        if (suggestions.isEmpty()) {
            g2.dispose()
            return
        }

        val grouped = suggestions.groupBy { it.category }
            .toSortedMap(compareBy { categoryOrder(it) })

        var y = headerHeight + JBUI.scale(4)
        val colWidth = (width - margin * 2) / columns

        for ((category, nodes) in grouped) {
            // Category header with colored dot
            g2.color = CategoryColors.forCategory(category)
            val dotSize = JBUI.scale(8)
            g2.fillOval(margin, y + (categoryHeaderHeight - dotSize) / 2, dotSize, dotSize)

            g2.font = headerFont
            g2.color = foreground
            g2.drawString(category.displayName, margin + dotSize + JBUI.scale(6),
                y + g2.fontMetrics.ascent + (categoryHeaderHeight - g2.fontMetrics.height) / 2)
            y += categoryHeaderHeight

            // Key badge entries in columns
            for ((i, node) in nodes.withIndex()) {
                val col = i % columns
                val x = margin + col * colWidth

                drawKeyBadge(g2, x, y, node)

                if (col == columns - 1 || i == nodes.size - 1) {
                    if (col == columns - 1) {
                        y += badgeHeight + entryGapY
                    } else if (i == nodes.size - 1) {
                        y += badgeHeight + entryGapY
                    }
                }
            }
            y += sectionGap
        }

        g2.dispose()
    }

    private fun drawKeyBadge(g2: Graphics2D, x: Int, y: Int, node: VimKeyNode) {
        g2.font = keyFont
        val keyFm = g2.fontMetrics
        val keyTextW = keyFm.stringWidth(node.key)
        val badgeW = keyTextW + badgeHPad * 2
        val badgeR = JBUI.scale(5)

        // Badge background
        g2.color = KEY_BADGE_BG
        g2.fillRoundRect(x, y, badgeW, badgeHeight, badgeR, badgeR)
        // Badge border
        g2.color = KEY_BADGE_BORDER
        g2.drawRoundRect(x, y, badgeW, badgeHeight, badgeR, badgeR)
        // Key text
        g2.color = foreground
        g2.drawString(node.key, x + badgeHPad, y + keyFm.ascent + badgeVPad)

        // Description text
        g2.font = descFont
        g2.color = JBColor(Color(0x66, 0x66, 0x66), Color(0xA0, 0xA0, 0xA0))
        val descX = x + badgeW + JBUI.scale(5)
        val descFm = g2.fontMetrics
        g2.drawString(node.description, descX, y + descFm.ascent + (badgeHeight - descFm.height) / 2)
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
}
