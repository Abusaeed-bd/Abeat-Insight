package com.abusaeed.rytmo.data

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class UpdateCopyTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val database = context.getDatabasePath("rytmo.db").also { it.parentFile!!.mkdirs() }

    @Test
    fun aCopyIsTakenOnceForEachNewVersionAndTwoAreKept() {
        database.writeText("one")
        UpdateCopy.atStart(context, version = 1, now = 100)
        UpdateCopy.atStart(context, version = 1, now = 200)
        assertEquals(listOf(100L), UpdateCopy.copies(context))
        UpdateCopy.atStart(context, version = 2, now = 300)
        UpdateCopy.atStart(context, version = 3, now = 400)
        assertEquals(listOf(400L, 300L), UpdateCopy.copies(context))
    }

    @Test
    fun aCopyCanBePutBack() {
        database.writeText("good")
        UpdateCopy.atStart(context, version = 1, now = 100)
        database.writeText("damaged")
        val log = java.io.File(database.path + "-wal").apply { writeText("newer") }
        UpdateCopy.restoreAtNextStart(context, 100)
        UpdateCopy.atStart(context, version = 1, now = 200)
        assertEquals("good", database.readText())
        // A log left from the damaged database would be applied on top of the restored one.
        assertFalse(log.exists())
    }

    @Test
    fun deletingRemovesTheCopies() {
        database.writeText("one")
        UpdateCopy.atStart(context, version = 1, now = 100)
        UpdateCopy.deleteAll(context)
        assertTrue(UpdateCopy.copies(context).isEmpty())
    }
}
