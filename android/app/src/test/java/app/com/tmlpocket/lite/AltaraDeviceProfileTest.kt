package app.com.tmlpocket.lite

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AltaraDeviceProfileTest {

    @Test
    fun classifiesInfinixHot50MaliG57AndMt6789AsLowTier() {
        // Even before EGL cache detects Mali-G57 (when upstream sees "mid"), MT6789 must classify as LOW.
        assertEquals(AltaraDeviceProfile.Tier.LOW, AltaraDeviceProfile.classify(5673L, "mid", "MT6789"))
        assertEquals(AltaraDeviceProfile.Tier.LOW, AltaraDeviceProfile.classify(5673L, "low", "MT6789"))
        assertEquals(AltaraDeviceProfile.Tier.LOW, AltaraDeviceProfile.classify(5673L, "mid", "MediaTek Helio G100"))
    }

    @Test
    fun classifiesRamBoundariesCorrectly() {
        // 4 GB phone reports ~3.6 GiB (3686 MiB)
        assertEquals(AltaraDeviceProfile.Tier.LOW, AltaraDeviceProfile.classify(3686L, "mid"))
        assertEquals(AltaraDeviceProfile.Tier.LOW, AltaraDeviceProfile.classify(4608L, "mid"))
        // 6 GB phone with mid GPU reports ~5.6 GiB (5734 MiB)
        assertEquals(AltaraDeviceProfile.Tier.MID, AltaraDeviceProfile.classify(5734L, "mid", "SM7325"))
        assertEquals(AltaraDeviceProfile.Tier.MID, AltaraDeviceProfile.classify(6656L, "high", "SM7325"))
        // 8 GB+ phone with high GPU
        assertEquals(AltaraDeviceProfile.Tier.HIGH, AltaraDeviceProfile.classify(7800L, "high", "SM8450"))
        assertEquals(AltaraDeviceProfile.Tier.HIGH, AltaraDeviceProfile.classify(11800L, "flagship", "SM8650"))
    }

    @Test
    fun selectsSwappyFriendlyLowFrameCapPerDisplayModes() {
        // Infinix Hot 50 supports 60/90/120 Hz: 45 FPS is a clean 2x divisor of 90 Hz when highRefreshRate=true
        assertEquals(45, AltaraDeviceProfile.selectSwappyFriendlyLowCap(listOf(60f, 90f, 120f), highRefreshRate = true))
        // If highRefreshRate is off, display stays at 60/120 Hz -> pick 60 so Swappy isn't bypassed
        assertEquals(60, AltaraDeviceProfile.selectSwappyFriendlyLowCap(listOf(60f, 90f, 120f), highRefreshRate = false))
        // 60/120 Hz-only display (no 90 Hz mode) -> 60 FPS
        assertEquals(60, AltaraDeviceProfile.selectSwappyFriendlyLowCap(listOf(60f, 120f), highRefreshRate = true))
        // 60 Hz-only display -> 60 FPS
        assertEquals(60, AltaraDeviceProfile.selectSwappyFriendlyLowCap(listOf(60f), highRefreshRate = true))
    }

    @Test
    fun appliesSmartDefaultsOnLowTierWithoutOverwritingUserChoices() {
        val prefs = JSONObject()
            .put("managedMemoryMode", "default")
            .put("gameFrameRateCap", 0)

        val res = AltaraDeviceProfile.applySmartDefaults(
            preferences = prefs,
            totalRamMiB = 5673L,
            upstreamRecommendedTier = "low",
            safeModeActive = false,
            socModel = "MT6789",
            supportedRefreshRatesHz = listOf(60f, 90f, 120f),
        )

        assertEquals(AltaraDeviceProfile.Tier.LOW, res.tier)
        assertFalse(res.safeModeBypassed)
        assertEquals("balanced", prefs.getString("managedMemoryMode"))
        assertTrue(prefs.getBoolean("shaderLowPrecision"))
        assertTrue(prefs.getBoolean("dynamicResolutionScale"))
        assertEquals(45, prefs.getInt("gameFrameRateCap"))
    }

    @Test
    fun preservesExplicitUserPreferencesOnLowTier() {
        val prefs = JSONObject()
            .put("managedMemoryMode", "aggressive")
            .put("shaderLowPrecision", false)
            .put("dynamicResolutionScale", false)
            .put("gameFrameRateCap", 60)

        val res = AltaraDeviceProfile.applySmartDefaults(
            preferences = prefs,
            totalRamMiB = 5673L,
            upstreamRecommendedTier = "low",
            safeModeActive = false,
            socModel = "MT6789",
            supportedRefreshRatesHz = listOf(60f, 90f, 120f),
        )

        assertTrue(res.appliedKeys.isEmpty())
        assertEquals("aggressive", prefs.getString("managedMemoryMode"))
        assertFalse(prefs.getBoolean("shaderLowPrecision"))
        assertFalse(prefs.getBoolean("dynamicResolutionScale"))
        assertEquals(60, prefs.getInt("gameFrameRateCap"))
    }

    @Test
    fun respectsExplicitUserSelectionOfDefaultManagedMemoryMode() {
        val prefs = JSONObject()
            .put("managedMemoryMode", "default")
            .put("shaderLowPrecision", false)
            .put("dynamicResolutionScale", false)
            .put("gameFrameRateCap", 60)

        val res = AltaraDeviceProfile.applySmartDefaults(
            preferences = prefs,
            totalRamMiB = 5673L,
            upstreamRecommendedTier = "low",
            safeModeActive = false,
            socModel = "MT6789",
            supportedRefreshRatesHz = listOf(60f, 90f, 120f),
            managedMemoryModeExplicit = true,
        )

        assertTrue(res.appliedKeys.isEmpty())
        assertEquals("default", prefs.getString("managedMemoryMode"))
    }

    @Test
    fun safeModeDisablesAllOverrides() {
        val prefs = JSONObject()
            .put("managedMemoryMode", "default")
            .put("gameFrameRateCap", 0)

        val res = AltaraDeviceProfile.applySmartDefaults(
            preferences = prefs,
            totalRamMiB = 3686L,
            upstreamRecommendedTier = "low",
            safeModeActive = true,
            socModel = "MT6789",
        )

        assertTrue(res.safeModeBypassed)
        assertTrue(res.appliedKeys.isEmpty())
        assertEquals("default", prefs.getString("managedMemoryMode"))
        assertFalse(prefs.has("shaderLowPrecision"))
        assertEquals(0, prefs.getInt("gameFrameRateCap"))
    }

    @Test
    fun highTierAppliesZeroOverrides() {
        val prefs = JSONObject().put("managedMemoryMode", "default")

        val res = AltaraDeviceProfile.applySmartDefaults(
            preferences = prefs,
            totalRamMiB = 8192L,
            upstreamRecommendedTier = "high",
            safeModeActive = false,
            socModel = "SM8450",
        )

        assertEquals(AltaraDeviceProfile.Tier.HIGH, res.tier)
        assertTrue(res.appliedKeys.isEmpty())
        assertEquals("default", prefs.getString("managedMemoryMode"))
    }
}
