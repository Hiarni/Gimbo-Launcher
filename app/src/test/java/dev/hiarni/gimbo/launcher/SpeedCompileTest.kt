package dev.hiarni.gimbo.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeedCompileTest {
    @Test fun onlyAndroid7To11() {
        assertEquals((24..30).toList(), (21..36).filter { speedCompileSupported(it, debug = false) })
        assertTrue((21..36).none { speedCompileSupported(it, debug = true) })
    }

    @Test fun commandNamesOnlyThisApp() {
        assertEquals(
            "/system/bin/cmd package compile -m speed -f dev.hiarni.gimbo.launcher",
            speedCompileCommand("dev.hiarni.gimbo.launcher").joinToString(" "),
        )
    }

    @Test fun onlySuccessCounts() {
        assertTrue(speedCompileSucceeded("Success\n"))
        assertFalse(speedCompileSucceeded("Failure: package dev.hiarni.gimbo.launcher could not be compiled\n"))
        assertFalse(speedCompileSucceeded("java.lang.SecurityException: Success is not allowed"))
        assertFalse(speedCompileSucceeded(""))
    }
}
