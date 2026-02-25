package com.github.vimkeysuggest.model

import com.github.vimkeysuggest.keymap.buildDefaultKeyTree
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class VimKeyTreeTest {

    private lateinit var tree: VimKeyTree

    @Before
    fun setUp() {
        tree = buildDefaultKeyTree()
    }

    @Test
    fun `normal mode root has expected operators`() {
        val suggestions = tree.getRootKeys(VimMode.NORMAL)
        val keys = suggestions.map { it.key }
        assertTrue("d" in keys)
        assertTrue("c" in keys)
        assertTrue("y" in keys)
    }

    @Test
    fun `normal mode root has expected motions`() {
        val suggestions = tree.getRootKeys(VimMode.NORMAL)
        val keys = suggestions.map { it.key }
        assertTrue("w" in keys)
        assertTrue("b" in keys)
        assertTrue("h" in keys)
        assertTrue("j" in keys)
        assertTrue("k" in keys)
        assertTrue("l" in keys)
    }

    @Test
    fun `after d in normal mode shows motions and text objects`() {
        val suggestions = tree.getSuggestions(VimMode.NORMAL, listOf("d"))
        val keys = suggestions.map { it.key }
        assertTrue("d should suggest w", "w" in keys)
        assertTrue("d should suggest $", "$" in keys)
        assertTrue("d should suggest d (dd)", "d" in keys)
        assertTrue("d should suggest i (text objects)", "i" in keys)
        assertTrue("d should suggest a (text objects)", "a" in keys)
    }

    @Test
    fun `di in normal mode shows text object targets`() {
        val suggestions = tree.getSuggestions(VimMode.NORMAL, listOf("d", "i"))
        val keys = suggestions.map { it.key }
        assertTrue("di should suggest w (inner word)", "w" in keys)
        assertTrue("di should suggest ( (inner parens)", "(" in keys)
        assertTrue("di should suggest \" (inner quotes)", "\"" in keys)
    }

    @Test
    fun `g prefix in normal mode shows g-commands`() {
        val suggestions = tree.getSuggestions(VimMode.NORMAL, listOf("g"))
        val keys = suggestions.map { it.key }
        assertTrue("g should suggest g (gg)", "g" in keys)
        assertTrue("g should suggest e", "e" in keys)
        assertTrue("g should suggest d (definition)", "d" in keys)
    }

    @Test
    fun `z prefix in normal mode shows scroll and fold commands`() {
        val suggestions = tree.getSuggestions(VimMode.NORMAL, listOf("z"))
        val keys = suggestions.map { it.key }
        assertTrue("z should suggest z (center)", "z" in keys)
        assertTrue("z should suggest o (open fold)", "o" in keys)
        assertTrue("z should suggest c (close fold)", "c" in keys)
    }

    @Test
    fun `visual mode has operators and motions`() {
        val suggestions = tree.getRootKeys(VimMode.VISUAL)
        val keys = suggestions.map { it.key }
        assertTrue("d" in keys)
        assertTrue("y" in keys)
        assertTrue("w" in keys)
    }

    @Test
    fun `visual mode has text objects via i prefix`() {
        val suggestions = tree.getSuggestions(VimMode.VISUAL, listOf("i"))
        val keys = suggestions.map { it.key }
        assertTrue("w" in keys)
        assertTrue("(" in keys)
    }

    @Test
    fun `operator pending mode has motions`() {
        val suggestions = tree.getRootKeys(VimMode.OPERATOR_PENDING)
        val keys = suggestions.map { it.key }
        assertTrue("w" in keys)
        assertTrue("b" in keys)
        assertTrue("$" in keys)
    }

    @Test
    fun `operator pending mode has text objects`() {
        val suggestions = tree.getSuggestions(VimMode.OPERATOR_PENDING, listOf("i"))
        val keys = suggestions.map { it.key }
        assertTrue("w" in keys)
        assertTrue("(" in keys)
        assertTrue("\"" in keys)
    }

    @Test
    fun `unknown sequence returns empty`() {
        val suggestions = tree.getSuggestions(VimMode.NORMAL, listOf("Z", "Z", "Z"))
        assertTrue(suggestions.isEmpty())
    }

    @Test
    fun `insert mode returns empty since no keys registered`() {
        val suggestions = tree.getRootKeys(VimMode.INSERT)
        assertTrue(suggestions.isEmpty())
    }

    @Test
    fun `suggestions have correct categories`() {
        val suggestions = tree.getSuggestions(VimMode.NORMAL, listOf("d"))
        val wNode = suggestions.find { it.key == "w" }
        assertNotNull(wNode)
        assertEquals(KeyCategory.MOTION, wNode!!.category)

        val dNode = suggestions.find { it.key == "d" }
        assertNotNull(dNode)
        assertEquals("delete line", dNode!!.description)
    }

    @Test
    fun `custom tree register and lookup`() {
        val custom = VimKeyTree()
        custom.register(VimMode.NORMAL, listOf("x", "y"), "custom action", KeyCategory.OTHER)
        val suggestions = custom.getSuggestions(VimMode.NORMAL, listOf("x"))
        assertEquals(1, suggestions.size)
        assertEquals("y", suggestions[0].key)
        assertEquals("custom action", suggestions[0].description)
    }
}
