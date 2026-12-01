package com.marfolog.noteswidgetformarkdown.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Nothing a debug build does may reach the real Firestore, the feedback of a real person's tap included. */
class FirestoreGuardTest {

    @Test
    fun `a debug build may not write, a release build may`() {
        assertFalse(FirestoreGuard.mayWrite(debugBuild = true))
        assertTrue(FirestoreGuard.mayWrite(debugBuild = false))
    }
}
