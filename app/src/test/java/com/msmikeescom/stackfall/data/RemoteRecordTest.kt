package com.msmikeescom.stackfall.data

import com.msmikeescom.stackfall.data.remote.RemoteRecord
import com.msmikeescom.stackfall.game.GameMode
import com.msmikeescom.stackfall.game.Record
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RemoteRecordTest {

    @Test
    fun `round trips through the database model`() {
        val record = Record("key", GameMode.LINES_25, 12345, 25, 7, 7, 3, true, 1_700_000_000_000)
        assertEquals(record, RemoteRecord.from(record).toRecord("key"))
    }

    @Test
    fun `unknown mode is skipped`() {
        assertNull(RemoteRecord(mode = "SOMETHING_NEW").toRecord("key"))
    }
}
