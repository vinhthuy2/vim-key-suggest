package com.github.vimkeysuggest.keymap

import com.github.vimkeysuggest.model.*

/**
 * Builds and returns a fully populated VimKeyTree with standard Vim key bindings.
 */
fun buildDefaultKeyTree(): VimKeyTree {
    val tree = VimKeyTree()
    registerNormalModeKeys(tree)
    registerOperatorPendingKeys(tree)
    registerVisualModeKeys(tree)
    return tree
}

private fun registerNormalModeKeys(tree: VimKeyTree) {
    val m = VimMode.NORMAL

    // --- Motions ---
    tree.register(m, listOf("h"), "left", KeyCategory.MOTION)
    tree.register(m, listOf("j"), "down", KeyCategory.MOTION)
    tree.register(m, listOf("k"), "up", KeyCategory.MOTION)
    tree.register(m, listOf("l"), "right", KeyCategory.MOTION)
    tree.register(m, listOf("w"), "word forward", KeyCategory.MOTION)
    tree.register(m, listOf("W"), "WORD forward", KeyCategory.MOTION)
    tree.register(m, listOf("b"), "word backward", KeyCategory.MOTION)
    tree.register(m, listOf("B"), "WORD backward", KeyCategory.MOTION)
    tree.register(m, listOf("e"), "end of word", KeyCategory.MOTION)
    tree.register(m, listOf("E"), "end of WORD", KeyCategory.MOTION)
    tree.register(m, listOf("0"), "start of line", KeyCategory.MOTION)
    tree.register(m, listOf("^"), "first non-blank", KeyCategory.MOTION)
    tree.register(m, listOf("$"), "end of line", KeyCategory.MOTION)
    tree.register(m, listOf("G"), "last line", KeyCategory.MOTION)
    tree.register(m, listOf("{"), "paragraph up", KeyCategory.MOTION)
    tree.register(m, listOf("}"), "paragraph down", KeyCategory.MOTION)
    tree.register(m, listOf("("), "sentence backward", KeyCategory.MOTION)
    tree.register(m, listOf(")"), "sentence forward", KeyCategory.MOTION)
    tree.register(m, listOf("%"), "matching bracket", KeyCategory.MOTION)
    tree.register(m, listOf("H"), "screen top", KeyCategory.MOTION)
    tree.register(m, listOf("M"), "screen middle", KeyCategory.MOTION)
    tree.register(m, listOf("L"), "screen bottom", KeyCategory.MOTION)

    // g-prefixed motions
    tree.register(m, listOf("g", "g"), "first line", KeyCategory.MOTION)
    tree.register(m, listOf("g", "e"), "end of previous word", KeyCategory.MOTION)
    tree.register(m, listOf("g", "E"), "end of previous WORD", KeyCategory.MOTION)
    tree.register(m, listOf("g", "j"), "display line down", KeyCategory.MOTION)
    tree.register(m, listOf("g", "k"), "display line up", KeyCategory.MOTION)
    tree.register(m, listOf("g", "0"), "display line start", KeyCategory.MOTION)
    tree.register(m, listOf("g", "$"), "display line end", KeyCategory.MOTION)
    tree.register(m, listOf("g", "d"), "go to definition", KeyCategory.MOTION)
    tree.register(m, listOf("g", "D"), "go to declaration", KeyCategory.MOTION)

    // Search motions
    tree.register(m, listOf("f"), "find char forward →", KeyCategory.SEARCH)
    tree.register(m, listOf("F"), "find char backward ←", KeyCategory.SEARCH)
    tree.register(m, listOf("t"), "till char forward →", KeyCategory.SEARCH)
    tree.register(m, listOf("T"), "till char backward ←", KeyCategory.SEARCH)
    tree.register(m, listOf(";"), "repeat f/t forward", KeyCategory.SEARCH)
    tree.register(m, listOf(","), "repeat f/t backward", KeyCategory.SEARCH)
    tree.register(m, listOf("/"), "search forward", KeyCategory.SEARCH)
    tree.register(m, listOf("?"), "search backward", KeyCategory.SEARCH)
    tree.register(m, listOf("n"), "next search match", KeyCategory.SEARCH)
    tree.register(m, listOf("N"), "previous search match", KeyCategory.SEARCH)
    tree.register(m, listOf("*"), "search word under cursor", KeyCategory.SEARCH)
    tree.register(m, listOf("#"), "search word backward", KeyCategory.SEARCH)

    // --- Operators (non-terminal — wait for motion/text-object) ---
    tree.register(m, listOf("d"), "delete", KeyCategory.OPERATOR, isTerminal = false)
    tree.register(m, listOf("c"), "change", KeyCategory.OPERATOR, isTerminal = false)
    tree.register(m, listOf("y"), "yank", KeyCategory.OPERATOR, isTerminal = false)
    tree.register(m, listOf(">"), "indent right", KeyCategory.OPERATOR, isTerminal = false)
    tree.register(m, listOf("<"), "indent left", KeyCategory.OPERATOR, isTerminal = false)
    tree.register(m, listOf("="), "auto-indent", KeyCategory.OPERATOR, isTerminal = false)
    tree.register(m, listOf("g", "u"), "lowercase", KeyCategory.OPERATOR, isTerminal = false)
    tree.register(m, listOf("g", "U"), "uppercase", KeyCategory.OPERATOR, isTerminal = false)
    tree.register(m, listOf("g", "~"), "toggle case", KeyCategory.OPERATOR, isTerminal = false)

    // Operator doubled (line-wise)
    tree.register(m, listOf("d", "d"), "delete line", KeyCategory.OPERATOR)
    tree.register(m, listOf("c", "c"), "change line", KeyCategory.OPERATOR)
    tree.register(m, listOf("y", "y"), "yank line", KeyCategory.OPERATOR)
    tree.register(m, listOf(">", ">"), "indent line right", KeyCategory.OPERATOR)
    tree.register(m, listOf("<", "<"), "indent line left", KeyCategory.OPERATOR)
    tree.register(m, listOf("=", "="), "auto-indent line", KeyCategory.OPERATOR)

    // Common operator + motion combos (shown as suggestions under operator)
    for (op in listOf("d", "c", "y")) {
        tree.register(m, listOf(op, "w"), "word forward", KeyCategory.MOTION)
        tree.register(m, listOf(op, "W"), "WORD forward", KeyCategory.MOTION)
        tree.register(m, listOf(op, "b"), "word backward", KeyCategory.MOTION)
        tree.register(m, listOf(op, "e"), "end of word", KeyCategory.MOTION)
        tree.register(m, listOf(op, "$"), "to end of line", KeyCategory.MOTION)
        tree.register(m, listOf(op, "0"), "to start of line", KeyCategory.MOTION)
        tree.register(m, listOf(op, "^"), "to first non-blank", KeyCategory.MOTION)
        tree.register(m, listOf(op, "G"), "to last line", KeyCategory.MOTION)
        tree.register(m, listOf(op, "g", "g"), "to first line", KeyCategory.MOTION)
        tree.register(m, listOf(op, "{"), "paragraph up", KeyCategory.MOTION)
        tree.register(m, listOf(op, "}"), "paragraph down", KeyCategory.MOTION)
        tree.register(m, listOf(op, "f"), "find char forward →", KeyCategory.SEARCH)
        tree.register(m, listOf(op, "t"), "till char forward →", KeyCategory.SEARCH)
        tree.register(m, listOf(op, "/"), "to search match", KeyCategory.SEARCH)

        // Text objects under operators
        tree.register(m, listOf(op, "i", "w"), "inner word", KeyCategory.TEXT_OBJECT)
        tree.register(m, listOf(op, "i", "W"), "inner WORD", KeyCategory.TEXT_OBJECT)
        tree.register(m, listOf(op, "i", "("), "inner parens", KeyCategory.TEXT_OBJECT)
        tree.register(m, listOf(op, "i", ")"), "inner parens", KeyCategory.TEXT_OBJECT)
        tree.register(m, listOf(op, "i", "["), "inner brackets", KeyCategory.TEXT_OBJECT)
        tree.register(m, listOf(op, "i", "]"), "inner brackets", KeyCategory.TEXT_OBJECT)
        tree.register(m, listOf(op, "i", "{"), "inner braces", KeyCategory.TEXT_OBJECT)
        tree.register(m, listOf(op, "i", "}"), "inner braces", KeyCategory.TEXT_OBJECT)
        tree.register(m, listOf(op, "i", "<"), "inner angle brackets", KeyCategory.TEXT_OBJECT)
        tree.register(m, listOf(op, "i", ">"), "inner angle brackets", KeyCategory.TEXT_OBJECT)
        tree.register(m, listOf(op, "i", "\""), "inner double quotes", KeyCategory.TEXT_OBJECT)
        tree.register(m, listOf(op, "i", "'"), "inner single quotes", KeyCategory.TEXT_OBJECT)
        tree.register(m, listOf(op, "i", "`"), "inner backticks", KeyCategory.TEXT_OBJECT)
        tree.register(m, listOf(op, "i", "t"), "inner tag", KeyCategory.TEXT_OBJECT)
        tree.register(m, listOf(op, "i", "p"), "inner paragraph", KeyCategory.TEXT_OBJECT)
        tree.register(m, listOf(op, "i", "s"), "inner sentence", KeyCategory.TEXT_OBJECT)

        tree.register(m, listOf(op, "a", "w"), "a word", KeyCategory.TEXT_OBJECT)
        tree.register(m, listOf(op, "a", "W"), "a WORD", KeyCategory.TEXT_OBJECT)
        tree.register(m, listOf(op, "a", "("), "a parens block", KeyCategory.TEXT_OBJECT)
        tree.register(m, listOf(op, "a", ")"), "a parens block", KeyCategory.TEXT_OBJECT)
        tree.register(m, listOf(op, "a", "["), "a bracket block", KeyCategory.TEXT_OBJECT)
        tree.register(m, listOf(op, "a", "]"), "a bracket block", KeyCategory.TEXT_OBJECT)
        tree.register(m, listOf(op, "a", "{"), "a brace block", KeyCategory.TEXT_OBJECT)
        tree.register(m, listOf(op, "a", "}"), "a brace block", KeyCategory.TEXT_OBJECT)
        tree.register(m, listOf(op, "a", "<"), "an angle bracket block", KeyCategory.TEXT_OBJECT)
        tree.register(m, listOf(op, "a", ">"), "an angle bracket block", KeyCategory.TEXT_OBJECT)
        tree.register(m, listOf(op, "a", "\""), "a double quoted string", KeyCategory.TEXT_OBJECT)
        tree.register(m, listOf(op, "a", "'"), "a single quoted string", KeyCategory.TEXT_OBJECT)
        tree.register(m, listOf(op, "a", "`"), "a backtick string", KeyCategory.TEXT_OBJECT)
        tree.register(m, listOf(op, "a", "t"), "a tag block", KeyCategory.TEXT_OBJECT)
        tree.register(m, listOf(op, "a", "p"), "a paragraph", KeyCategory.TEXT_OBJECT)
        tree.register(m, listOf(op, "a", "s"), "a sentence", KeyCategory.TEXT_OBJECT)
    }

    // D, C, Y shortcuts
    tree.register(m, listOf("D"), "delete to end of line", KeyCategory.OPERATOR)
    tree.register(m, listOf("C"), "change to end of line", KeyCategory.OPERATOR)
    tree.register(m, listOf("Y"), "yank line", KeyCategory.OPERATOR)
    tree.register(m, listOf("x"), "delete char", KeyCategory.OPERATOR)
    tree.register(m, listOf("X"), "delete char before", KeyCategory.OPERATOR)
    tree.register(m, listOf("s"), "substitute char", KeyCategory.OPERATOR)
    tree.register(m, listOf("S"), "substitute line", KeyCategory.OPERATOR)
    tree.register(m, listOf("r"), "replace char", KeyCategory.OPERATOR)
    tree.register(m, listOf("R"), "replace mode", KeyCategory.OPERATOR)
    tree.register(m, listOf("J"), "join lines", KeyCategory.OPERATOR)

    // Insert mode entry
    tree.register(m, listOf("i"), "insert before cursor", KeyCategory.OTHER)
    tree.register(m, listOf("I"), "insert at line start", KeyCategory.OTHER)
    tree.register(m, listOf("a"), "append after cursor", KeyCategory.OTHER)
    tree.register(m, listOf("A"), "append at line end", KeyCategory.OTHER)
    tree.register(m, listOf("o"), "open line below", KeyCategory.OTHER)
    tree.register(m, listOf("O"), "open line above", KeyCategory.OTHER)

    // Visual mode entry
    tree.register(m, listOf("v"), "visual mode", KeyCategory.OTHER)
    tree.register(m, listOf("V"), "visual line mode", KeyCategory.OTHER)

    // Undo / Redo
    tree.register(m, listOf("u"), "undo", KeyCategory.OTHER)

    // Paste
    tree.register(m, listOf("p"), "paste after", KeyCategory.OTHER)
    tree.register(m, listOf("P"), "paste before", KeyCategory.OTHER)

    // Marks
    tree.register(m, listOf("m"), "set mark", KeyCategory.MARK, isTerminal = false)
    tree.register(m, listOf("'"), "go to mark line", KeyCategory.MARK, isTerminal = false)
    tree.register(m, listOf("`"), "go to mark position", KeyCategory.MARK, isTerminal = false)

    // Scrolling
    tree.register(m, listOf("z", "z"), "center cursor line", KeyCategory.SCROLL)
    tree.register(m, listOf("z", "t"), "cursor line to top", KeyCategory.SCROLL)
    tree.register(m, listOf("z", "b"), "cursor line to bottom", KeyCategory.SCROLL)

    // Folding
    tree.register(m, listOf("z", "o"), "open fold", KeyCategory.FOLD)
    tree.register(m, listOf("z", "c"), "close fold", KeyCategory.FOLD)
    tree.register(m, listOf("z", "a"), "toggle fold", KeyCategory.FOLD)
    tree.register(m, listOf("z", "O"), "open all folds at cursor", KeyCategory.FOLD)
    tree.register(m, listOf("z", "C"), "close all folds at cursor", KeyCategory.FOLD)
    tree.register(m, listOf("z", "M"), "close all folds", KeyCategory.FOLD)
    tree.register(m, listOf("z", "R"), "open all folds", KeyCategory.FOLD)

    // Macros
    tree.register(m, listOf("q"), "record macro", KeyCategory.OTHER, isTerminal = false)
    tree.register(m, listOf("@"), "play macro", KeyCategory.OTHER, isTerminal = false)

    // Registers
    tree.register(m, listOf("\""), "use register", KeyCategory.OTHER, isTerminal = false)

    // Repeat
    tree.register(m, listOf("."), "repeat last change", KeyCategory.OTHER)

    // Window commands (Ctrl-W prefix represented as <C-w>)
    // These are registered under "w" prefix as a simplification
}

private fun registerOperatorPendingKeys(tree: VimKeyTree) {
    val m = VimMode.OPERATOR_PENDING

    // Motions available after an operator
    tree.register(m, listOf("w"), "word forward", KeyCategory.MOTION)
    tree.register(m, listOf("W"), "WORD forward", KeyCategory.MOTION)
    tree.register(m, listOf("b"), "word backward", KeyCategory.MOTION)
    tree.register(m, listOf("B"), "WORD backward", KeyCategory.MOTION)
    tree.register(m, listOf("e"), "end of word", KeyCategory.MOTION)
    tree.register(m, listOf("E"), "end of WORD", KeyCategory.MOTION)
    tree.register(m, listOf("0"), "start of line", KeyCategory.MOTION)
    tree.register(m, listOf("^"), "first non-blank", KeyCategory.MOTION)
    tree.register(m, listOf("$"), "end of line", KeyCategory.MOTION)
    tree.register(m, listOf("G"), "to last line", KeyCategory.MOTION)
    tree.register(m, listOf("g", "g"), "to first line", KeyCategory.MOTION)
    tree.register(m, listOf("{"), "paragraph up", KeyCategory.MOTION)
    tree.register(m, listOf("}"), "paragraph down", KeyCategory.MOTION)
    tree.register(m, listOf("f"), "find char forward →", KeyCategory.SEARCH)
    tree.register(m, listOf("F"), "find char backward ←", KeyCategory.SEARCH)
    tree.register(m, listOf("t"), "till char forward →", KeyCategory.SEARCH)
    tree.register(m, listOf("T"), "till char backward ←", KeyCategory.SEARCH)
    tree.register(m, listOf("/"), "to search match", KeyCategory.SEARCH)
    tree.register(m, listOf("?"), "to search match backward", KeyCategory.SEARCH)
    tree.register(m, listOf("%"), "matching bracket", KeyCategory.MOTION)

    // Text objects
    tree.register(m, listOf("i", "w"), "inner word", KeyCategory.TEXT_OBJECT)
    tree.register(m, listOf("i", "W"), "inner WORD", KeyCategory.TEXT_OBJECT)
    tree.register(m, listOf("i", "("), "inner parens", KeyCategory.TEXT_OBJECT)
    tree.register(m, listOf("i", ")"), "inner parens", KeyCategory.TEXT_OBJECT)
    tree.register(m, listOf("i", "["), "inner brackets", KeyCategory.TEXT_OBJECT)
    tree.register(m, listOf("i", "]"), "inner brackets", KeyCategory.TEXT_OBJECT)
    tree.register(m, listOf("i", "{"), "inner braces", KeyCategory.TEXT_OBJECT)
    tree.register(m, listOf("i", "}"), "inner braces", KeyCategory.TEXT_OBJECT)
    tree.register(m, listOf("i", "\""), "inner double quotes", KeyCategory.TEXT_OBJECT)
    tree.register(m, listOf("i", "'"), "inner single quotes", KeyCategory.TEXT_OBJECT)
    tree.register(m, listOf("i", "`"), "inner backticks", KeyCategory.TEXT_OBJECT)
    tree.register(m, listOf("i", "t"), "inner tag", KeyCategory.TEXT_OBJECT)
    tree.register(m, listOf("i", "p"), "inner paragraph", KeyCategory.TEXT_OBJECT)
    tree.register(m, listOf("i", "s"), "inner sentence", KeyCategory.TEXT_OBJECT)

    tree.register(m, listOf("a", "w"), "a word", KeyCategory.TEXT_OBJECT)
    tree.register(m, listOf("a", "W"), "a WORD", KeyCategory.TEXT_OBJECT)
    tree.register(m, listOf("a", "("), "a parens block", KeyCategory.TEXT_OBJECT)
    tree.register(m, listOf("a", ")"), "a parens block", KeyCategory.TEXT_OBJECT)
    tree.register(m, listOf("a", "["), "a bracket block", KeyCategory.TEXT_OBJECT)
    tree.register(m, listOf("a", "]"), "a bracket block", KeyCategory.TEXT_OBJECT)
    tree.register(m, listOf("a", "{"), "a brace block", KeyCategory.TEXT_OBJECT)
    tree.register(m, listOf("a", "}"), "a brace block", KeyCategory.TEXT_OBJECT)
    tree.register(m, listOf("a", "\""), "a double quoted string", KeyCategory.TEXT_OBJECT)
    tree.register(m, listOf("a", "'"), "a single quoted string", KeyCategory.TEXT_OBJECT)
    tree.register(m, listOf("a", "`"), "a backtick string", KeyCategory.TEXT_OBJECT)
    tree.register(m, listOf("a", "t"), "a tag block", KeyCategory.TEXT_OBJECT)
    tree.register(m, listOf("a", "p"), "a paragraph", KeyCategory.TEXT_OBJECT)
    tree.register(m, listOf("a", "s"), "a sentence", KeyCategory.TEXT_OBJECT)
}

private fun registerVisualModeKeys(tree: VimKeyTree) {
    // Visual mode shares most motions with normal mode
    for (mode in listOf(VimMode.VISUAL, VimMode.VISUAL_LINE, VimMode.VISUAL_BLOCK)) {
        // Motions
        tree.register(mode, listOf("h"), "left", KeyCategory.MOTION)
        tree.register(mode, listOf("j"), "down", KeyCategory.MOTION)
        tree.register(mode, listOf("k"), "up", KeyCategory.MOTION)
        tree.register(mode, listOf("l"), "right", KeyCategory.MOTION)
        tree.register(mode, listOf("w"), "word forward", KeyCategory.MOTION)
        tree.register(mode, listOf("W"), "WORD forward", KeyCategory.MOTION)
        tree.register(mode, listOf("b"), "word backward", KeyCategory.MOTION)
        tree.register(mode, listOf("B"), "WORD backward", KeyCategory.MOTION)
        tree.register(mode, listOf("e"), "end of word", KeyCategory.MOTION)
        tree.register(mode, listOf("E"), "end of WORD", KeyCategory.MOTION)
        tree.register(mode, listOf("0"), "start of line", KeyCategory.MOTION)
        tree.register(mode, listOf("^"), "first non-blank", KeyCategory.MOTION)
        tree.register(mode, listOf("$"), "end of line", KeyCategory.MOTION)
        tree.register(mode, listOf("G"), "last line", KeyCategory.MOTION)
        tree.register(mode, listOf("g", "g"), "first line", KeyCategory.MOTION)
        tree.register(mode, listOf("{"), "paragraph up", KeyCategory.MOTION)
        tree.register(mode, listOf("}"), "paragraph down", KeyCategory.MOTION)
        tree.register(mode, listOf("%"), "matching bracket", KeyCategory.MOTION)

        // Operators (act on selection)
        tree.register(mode, listOf("d"), "delete selection", KeyCategory.OPERATOR)
        tree.register(mode, listOf("c"), "change selection", KeyCategory.OPERATOR)
        tree.register(mode, listOf("y"), "yank selection", KeyCategory.OPERATOR)
        tree.register(mode, listOf(">"), "indent right", KeyCategory.OPERATOR)
        tree.register(mode, listOf("<"), "indent left", KeyCategory.OPERATOR)
        tree.register(mode, listOf("="), "auto-indent", KeyCategory.OPERATOR)
        tree.register(mode, listOf("~"), "toggle case", KeyCategory.OPERATOR)
        tree.register(mode, listOf("u"), "lowercase", KeyCategory.OPERATOR)
        tree.register(mode, listOf("U"), "uppercase", KeyCategory.OPERATOR)
        tree.register(mode, listOf("J"), "join lines", KeyCategory.OPERATOR)

        // Search
        tree.register(mode, listOf("f"), "find char forward →", KeyCategory.SEARCH)
        tree.register(mode, listOf("F"), "find char backward ←", KeyCategory.SEARCH)
        tree.register(mode, listOf("t"), "till char forward →", KeyCategory.SEARCH)
        tree.register(mode, listOf("T"), "till char backward ←", KeyCategory.SEARCH)

        // Text objects
        tree.register(mode, listOf("i", "w"), "inner word", KeyCategory.TEXT_OBJECT)
        tree.register(mode, listOf("i", "W"), "inner WORD", KeyCategory.TEXT_OBJECT)
        tree.register(mode, listOf("i", "("), "inner parens", KeyCategory.TEXT_OBJECT)
        tree.register(mode, listOf("i", ")"), "inner parens", KeyCategory.TEXT_OBJECT)
        tree.register(mode, listOf("i", "{"), "inner braces", KeyCategory.TEXT_OBJECT)
        tree.register(mode, listOf("i", "}"), "inner braces", KeyCategory.TEXT_OBJECT)
        tree.register(mode, listOf("i", "["), "inner brackets", KeyCategory.TEXT_OBJECT)
        tree.register(mode, listOf("i", "]"), "inner brackets", KeyCategory.TEXT_OBJECT)
        tree.register(mode, listOf("i", "\""), "inner double quotes", KeyCategory.TEXT_OBJECT)
        tree.register(mode, listOf("i", "'"), "inner single quotes", KeyCategory.TEXT_OBJECT)
        tree.register(mode, listOf("i", "`"), "inner backticks", KeyCategory.TEXT_OBJECT)
        tree.register(mode, listOf("i", "t"), "inner tag", KeyCategory.TEXT_OBJECT)
        tree.register(mode, listOf("a", "w"), "a word", KeyCategory.TEXT_OBJECT)
        tree.register(mode, listOf("a", "W"), "a WORD", KeyCategory.TEXT_OBJECT)
        tree.register(mode, listOf("a", "("), "a parens block", KeyCategory.TEXT_OBJECT)
        tree.register(mode, listOf("a", ")"), "a parens block", KeyCategory.TEXT_OBJECT)
        tree.register(mode, listOf("a", "{"), "a brace block", KeyCategory.TEXT_OBJECT)
        tree.register(mode, listOf("a", "}"), "a brace block", KeyCategory.TEXT_OBJECT)
        tree.register(mode, listOf("a", "["), "a bracket block", KeyCategory.TEXT_OBJECT)
        tree.register(mode, listOf("a", "]"), "a bracket block", KeyCategory.TEXT_OBJECT)
        tree.register(mode, listOf("a", "\""), "a double quoted string", KeyCategory.TEXT_OBJECT)
        tree.register(mode, listOf("a", "'"), "a single quoted string", KeyCategory.TEXT_OBJECT)
        tree.register(mode, listOf("a", "`"), "a backtick string", KeyCategory.TEXT_OBJECT)
        tree.register(mode, listOf("a", "t"), "a tag block", KeyCategory.TEXT_OBJECT)

        // Mode switching
        tree.register(mode, listOf("o"), "swap selection end", KeyCategory.OTHER)
        tree.register(mode, listOf("v"), "to char-wise visual", KeyCategory.OTHER)
        tree.register(mode, listOf("V"), "to line-wise visual", KeyCategory.OTHER)
    }
}
