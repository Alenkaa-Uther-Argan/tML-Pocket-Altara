package app.com.tmlpocket.lite

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AltaraSafeModeTest {

    @Test
    fun twoConsecutiveEarlyCrashesActivateSafeMode() {
        var state = AltaraSafeMode.State()
        state = AltaraSafeMode.onLaunch(state, overridesApplied = true)
        state = AltaraSafeMode.onCrashExit(state, launchStartedMs = 1_000L, hadFirstFrame = false, nowMs = 12_000L)
        assertFalse(state.safeModeActive)
        assertEquals(1, state.consecutiveEarlyCrashes)

        state = AltaraSafeMode.onLaunch(state, overridesApplied = true)
        state = AltaraSafeMode.onCrashExit(state, launchStartedMs = 20_000L, hadFirstFrame = true, nowMs = 50_000L)
        assertTrue(state.safeModeActive)
        assertEquals(2, state.consecutiveEarlyCrashes)
        assertTrue(state.reason.contains("Upstream Default"))
    }

    @Test
    fun stableExitResetsCrashCounter() {
        var state = AltaraSafeMode.State()
        state = AltaraSafeMode.onLaunch(state, overridesApplied = true)
        state = AltaraSafeMode.onCrashExit(state, launchStartedMs = 1_000L, hadFirstFrame = false, nowMs = 5_000L)
        assertEquals(1, state.consecutiveEarlyCrashes)

        state = AltaraSafeMode.onLaunch(state, overridesApplied = true)
        state = AltaraSafeMode.onStableExit(state)
        assertFalse(state.safeModeActive)
        assertEquals(0, state.consecutiveEarlyCrashes)
    }

    @Test
    fun lateCrashAfterFirstFrameDoesNotTriggerSafeMode() {
        var state = AltaraSafeMode.State()
        state = AltaraSafeMode.onLaunch(state, overridesApplied = true)
        state = AltaraSafeMode.onCrashExit(state, launchStartedMs = 1_000L, hadFirstFrame = true, nowMs = 120_000L)
        assertFalse(state.safeModeActive)
        assertEquals(0, state.consecutiveEarlyCrashes)
    }

    @Test
    fun crashWithoutOverridesDoesNotTriggerSafeMode() {
        var state = AltaraSafeMode.State()
        state = AltaraSafeMode.onLaunch(state, overridesApplied = false)
        state = AltaraSafeMode.onCrashExit(state, launchStartedMs = 1_000L, hadFirstFrame = false, nowMs = 5_000L)
        assertFalse(state.safeModeActive)
        assertEquals(0, state.consecutiveEarlyCrashes)
    }

    @Test
    fun clearResetsSafeModeState() {
        val active = AltaraSafeMode.State(
            safeModeActive = true,
            consecutiveEarlyCrashes = 2,
            lastLaunchUsedOverrides = false,
            reason = "test",
        )
        val cleared = AltaraSafeMode.onClear(active)
        assertFalse(cleared.safeModeActive)
        assertEquals(0, cleared.consecutiveEarlyCrashes)
        assertEquals("", cleared.reason)
    }
}
