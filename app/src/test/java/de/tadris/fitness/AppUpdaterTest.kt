package de.tadris.fitness

import de.tadris.fitness.update.AppUpdater
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdaterTest {
    @Test
    fun newerVersions() {
        assertTrue(AppUpdater.isNewer("1.0.4", "1.0.3"))
        assertTrue(AppUpdater.isNewer("1.1", "1.0.9"))
        assertTrue(AppUpdater.isNewer("1.0.10", "1.0.9"))
        assertTrue(AppUpdater.isNewer("2.0.0", "1.9.9"))
    }

    @Test
    fun sameOrOlder() {
        assertFalse(AppUpdater.isNewer("1.0.3", "1.0.3"))
        assertFalse(AppUpdater.isNewer("1.0", "1.0.0"))
        assertFalse(AppUpdater.isNewer("1.0.2", "1.0.3"))
        assertFalse(AppUpdater.isNewer("0.9.9", "1.0.0"))
    }
}
