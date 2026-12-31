package app.com.tmlpocket.lite

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AltaraDeviceProfileTest {

    @Test
    fun classifiesInfinixHot50MaliG57AsLowTier() {
        // Infinix Hot 50 reports ~5.5 GiB (5632 MiB) RAM, upstream classifies Mali-G57 as "low"
        assertEquals(AltaraDeviceProfile.Tier.LOW, AltaraDeviceProfile.classify(5632L, "low"))
    }

    @Test
    fun classifiesRamBoundariesCorrectly() {
        // 4 GB phone reports ~3.6 GiB (3686 MiB)
        assertEquals(AltaraDeviceProfile.Tier.LOW, AltaraDeviceProfile.classify(3686L, "mid"))
        assertEquals(AltaraDeviceProfile.Tier.LOW, AltaraDeviceProfile.classify(4608L, "mid"))
        // 6 GB phone with mid GPU reports ~5.6 GiB (5734 MiB)
        assertEquals(AltaraDeviceProfile.Tier.MID, AltaraDeviceProfile.classify(5734L, "mid"))
        assertEquals(AltaraDeviceProfile.Tier.MID, AltaraDeviceProfile.classify(6656L, "high"))
        // 8 GB+ phone with high GPU
        assertEquals(AltaraDeviceProfile.Tier.HIGH, AltaraDeviceProfile.classify(7800L, "high"))
        assertEquals(AltaraDeviceProfile.Tier.HIGH, AltaraDeviceProfile.classify(11800L, "flagship"))
    }

    @Test
    fun appliesSmartDefaultsOnLowTierWithoutOverwritingUserChoices() {
        val prefs = JSONObject()
            .put("managedMemoryMode", "default")
            .put("gameFrameRateCap", 0)

        val res = AltaraDeviceProfile.applySmartDefaults(
            preferences = prefs,
            totalRamMiB = 5632L,
            upstreamRecommendedTier = "low",
            safeModeActive = false,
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
            totalRamMiB = 5632L,
            upstreamRecommendedTier = "low",
            safeModeActive = false,
        )

        assertTrue(res.appliedKeys.isEmpty())
        assertEquals("aggressive", prefs.getString("managedMemoryMode"))
        assertFalse(prefs.getBoolean("shaderLowPrecision"))
        assertFalse(prefs.getBoolean("dynamicResolutionScale"))
        assertEquals(60, prefs.getInt("gameFrameRateCap"))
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
        )

        assertEquals(AltaraDeviceProfile.Tier.HIGH, res.tier)
        assertTrue(res.appliedKeys.isEmpty())
        assertEquals("default", prefs.getString("managedMemoryMode"))
    }
}
