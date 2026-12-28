package com.abusaeed.rytmo.data

import android.app.Application
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Saved history must still be there after an update. These open databases as older versions left them. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class MigrationTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    private val daily = "CREATE TABLE IF NOT EXISTS `daily` (`date` TEXT NOT NULL, `asleepMin` INTEGER, " +
        "`inBedMin` INTEGER, `awakeMin` INTEGER, `deepMin` INTEGER, `remMin` INTEGER, `lightMin` INTEGER, " +
        "`bedTime` INTEGER, `wakeTime` INTEGER, `hrvMs` REAL, `sleepHr` REAL, `spo2` REAL, `steps` INTEGER, " +
        "`activeKcal` REAL, `sleepSource` TEXT, `stepsSource` TEXT, PRIMARY KEY(`date`))"

    private fun old(name: String, version: Int, vararg statements: String) {
        val path = context.getDatabasePath(name)
        path.parentFile!!.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(path, null).use { db ->
            statements.forEach(db::execSQL)
            db.version = version
        }
    }

    @Test
    fun daysSavedByVersion2AreKept() {
        old("two.db", 2, daily, "INSERT INTO daily (date, asleepMin, steps) VALUES ('2026-12-01', 420, 5000)")
        val database = RytmoDatabase.build(context, "two.db")
        val day = runBlocking { database.days().all() }.single()
        assertEquals("2026-12-01", day.date)
        assertEquals(420, day.asleepMin)
        assertEquals(5000L, day.steps)
        assertNull(day.load)
        database.close()
    }

    @Test
    fun whatWasWrittenInVersion3IsKept() {
        old(
            "three.db", 3, daily,
            "ALTER TABLE `daily` ADD COLUMN `load` REAL",
            "CREATE TABLE `raw_day` (`date` TEXT NOT NULL, `data` BLOB NOT NULL, PRIMARY KEY(`date`))",
            "CREATE TABLE `journal` (`date` TEXT NOT NULL, `tag` TEXT NOT NULL, PRIMARY KEY(`date`, `tag`))",
            "CREATE TABLE `logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`time` INTEGER NOT NULL, `type` TEXT NOT NULL, `value` REAL NOT NULL, `note` TEXT NOT NULL)",
            "CREATE TABLE `feedback` (`date` TEXT NOT NULL, `advice` TEXT NOT NULL, " +
                "`helpful` INTEGER NOT NULL, PRIMARY KEY(`date`, `advice`))",
            "INSERT INTO daily (date, load) VALUES ('2026-12-02', 8.5)",
            "INSERT INTO journal VALUES ('2026-12-02', 'caffeine')",
            "INSERT INTO logs (time, type, value, note) VALUES (1, 'water', 250, '')",
        )
        val database = RytmoDatabase.build(context, "three.db")
        runBlocking {
            assertEquals(8.5, database.days().all().single().load!!, 0.0)
            assertEquals("caffeine", database.notes().journal().single().tag)
            assertEquals(250.0, database.notes().logs().single().value, 0.0)
            assertEquals(0, database.trips().all().size)
        }
        database.close()
    }
}
