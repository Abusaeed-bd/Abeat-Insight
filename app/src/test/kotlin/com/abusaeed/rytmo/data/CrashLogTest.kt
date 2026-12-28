package com.abusaeed.rytmo.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CrashLogTest {
    @Test
    fun theReportNamesTheErrorsButNeverTheirMessages() {
        val report = CrashLog.describe(IllegalStateException("heart rate 72", RuntimeException("weight 80")))
        assertTrue("java.lang.IllegalStateException" in report)
        assertTrue("caused by java.lang.RuntimeException" in report)
        assertTrue("CrashLogTest" in report)
        assertFalse("72" in report.lineSequence().first())
        assertFalse("heart rate" in report)
        assertFalse("weight" in report)
    }
}
