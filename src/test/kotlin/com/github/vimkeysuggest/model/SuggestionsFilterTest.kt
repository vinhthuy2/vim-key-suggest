package com.github.vimkeysuggest.model

import com.github.vimkeysuggest.keymap.buildDefaultKeyTree
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/**
 * Tests the search/filter logic that will be used by the side panel.
 * Filtering is done on the list of VimKeyNodes returned by the key tree.
 */
class SuggestionsFilterTest {

    private lateinit var tree: VimKeyTree

    @Before
    fun setUp() {
        tree = buildDefaultKeyTree()
    }

    private fun filterSuggestions(
        suggestions: List<VimKeyNode>,
        query: String
    ): List<VimKeyNode> {
        if (query.isBlank()) return suggestions
        val q = query.lowercase()
        return suggestions.filter { node ->
            node.key.lowercase().contains(q) ||
            node.description.lowercase().contains(q) ||
            node.category.displayName.lowercase().contains(q)
        }
    }

    @Test
    fun `empty query returns all suggestions`() {
        val suggestions = tree.getRootKeys(VimMode.NORMAL)
        val filtered = filterSuggestions(suggestions, "")
        assertEquals(suggestions.size, filtered.size)
    }

    @Test
    fun `filter by key matches exact key`() {
        val suggestions = tree.getRootKeys(VimMode.NORMAL)
        val filtered = filterSuggestions(suggestions, "w")
        assertTrue(filtered.any { it.key == "w" })
        assertTrue(filtered.any { it.key == "W" }) // W also contains 'w' lowercase
    }

    @Test
    fun `filter by description word`() {
        val suggestions = tree.getRootKeys(VimMode.NORMAL)
        val filtered = filterSuggestions(suggestions, "word")
        assertTrue("Should find 'word forward'", filtered.any { it.description.contains("word") })
        // Should not include non-word motions
        assertFalse("Should not find 'down'", filtered.any { it.description == "down" })
    }

    @Test
    fun `filter by category name`() {
        val suggestions = tree.getRootKeys(VimMode.NORMAL)
        val filtered = filterSuggestions(suggestions, "operator")
        assertTrue("Should find operators", filtered.all { it.category == KeyCategory.OPERATOR })
    }

    @Test
    fun `filter by description after pressing di`() {
        val suggestions = tree.getSuggestions(VimMode.NORMAL, listOf("d", "i"))
        val filtered = filterSuggestions(suggestions, "inner")
        assertTrue("All filtered should be text objects with 'inner'",
            filtered.all { it.description.contains("inner") })
        assertTrue("Should have inner word", filtered.any { it.description == "inner word" })
    }

    @Test
    fun `filter with no match returns empty`() {
        val suggestions = tree.getRootKeys(VimMode.NORMAL)
        val filtered = filterSuggestions(suggestions, "xyznonexistent")
        assertTrue(filtered.isEmpty())
    }

    @Test
    fun `filter is case insensitive`() {
        val suggestions = tree.getRootKeys(VimMode.NORMAL)
        val upper = filterSuggestions(suggestions, "WORD")
        val lower = filterSuggestions(suggestions, "word")
        assertEquals(upper.size, lower.size)
    }
}
