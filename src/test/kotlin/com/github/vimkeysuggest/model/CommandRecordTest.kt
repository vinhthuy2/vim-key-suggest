package com.github.vimkeysuggest.model

import org.junit.Assert.*
import org.junit.Test

class CommandRecordTest {

    @Test
    fun `completed command has OK status label`() {
        val record = CommandRecord(keys = "dd", mode = VimMode.NORMAL, completed = true)
        assertEquals("OK", record.statusLabel)
    }

    @Test
    fun `canceled command has ESC status label`() {
        val record = CommandRecord(keys = "d", mode = VimMode.NORMAL, completed = false)
        assertEquals("ESC", record.statusLabel)
    }

    @Test
    fun `record preserves all fields`() {
        val ts = 1700000000000L
        val record = CommandRecord(keys = "diw", mode = VimMode.OPERATOR_PENDING, timestamp = ts, completed = true)
        assertEquals("diw", record.keys)
        assertEquals(VimMode.OPERATOR_PENDING, record.mode)
        assertEquals(ts, record.timestamp)
        assertTrue(record.completed)
    }
}
