package app.com.tmlpocket.lite

import android.content.Context
import android.util.Log
import org.json.JSONObject

/**
 * Altara hardware profile & smart defaults for low-RAM (4-6 GB) and low-tier GPU (e.g. Mali-G57) devices.
 *
 * Only fills in unset / default upstream settings for the current launch without mutating saved user
 * preferences, and yields completely when [AltaraSafeMode] is active.
 */
object AltaraDeviceProfile {
    private const val TAG = "tMLAltaraProfile"

    const val RAM_LOW_CEILING_MIB = 4608L   // <= 4.5 GiB (covers marketed 4 GB phones ~3.5-3.85 GiB)
    const val RAM_MID_CEILING_MIB = 6656L   // <= 6.5 GiB (covers marketed 6 GB phones ~5.4-5.85 GiB)

    enum class Tier { LOW, MID, HIGH }

    data class EffectiveOverrides(
        val tier: Tier,
        val safeModeBypassed: Boolean,
        val appliedKeys: List<String>,
    )

    fun classify(totalRamMiB: Long, upstreamRecommendedTier: String): Tier {
        if (upstreamRecommendedTier.equals("low", ignoreCase = true)) return Tier.LOW
        if (totalRamMiB in 1L..RAM_LOW_CEILING_MIB) return Tier.LOW
        if (totalRamMiB in (RAM_LOW_CEILING_MIB + 1L)..RAM_MID_CEILING_MIB) return Tier.MID
        return Tier.HIGH
    }

    /**
     * Pure logic entry point (JVM unit-testable without Android Context).
     * Applies Altara smart defaults to [preferences] in-place only when [safeModeActive] is false
     * and the user has not explicitly customized each setting.
     */
    fun applySmartDefaults(
        preferences: JSONObject,
        totalRamMiB: Long,
        upstreamRecommendedTier: String,
        safeModeActive: Boolean,
    ): EffectiveOverrides {
        val tier = classify(totalRamMiB, upstreamRecommendedTier)
        if (safeModeActive) {
            return EffectiveOverrides(tier = tier, safeModeBypassed = true, appliedKeys = emptyList())
        }

        val applied = mutableListOf<String>()
        when (tier) {
            Tier.LOW -> {
                if (preferences.optString("managedMemoryMode", "default") == "default") {
                    preferences.put("managedMemoryMode", "balanced")
                    applied += "managedMemoryMode=balanced"
                }
                if (!preferences.has("shaderLowPrecision")) {
                    preferences.put("shaderLowPrecision", true)
                    applied += "shaderLowPrecision=true"
                }
                if (!preferences.has("dynamicResolutionScale")) {
                    preferences.put("dynamicResolutionScale", true)
                    applied += "dynamicResolutionScale=true"
                }
                if (!preferences.has("gameFrameRateCap") || preferences.optInt("gameFrameRateCap", 0) == 0) {
                    preferences.put("gameFrameRateCap", 45)
                    applied += "gameFrameRateCap=45"
                }
            }

            Tier.MID -> {
                if (preferences.optString("managedMemoryMode", "default") == "default") {
                    preferences.put("managedMemoryMode", "balanced")
                    applied += "managedMemoryMode=balanced"
                }
            }

            Tier.HIGH -> {
                // Zero overrides on 8 GB+ devices with mid/high GPUs: behave identically to upstream.
            }
        }
        return EffectiveOverrides(tier = tier, safeModeBypassed = false, appliedKeys = applied)
    }

    fun applyForLaunch(
        context: Context,
        preferences: JSONObject,
        upstreamRecommendedTier: String,
        totalRamMiB: Long,
    ): EffectiveOverrides {
        val safeMode = AltaraSafeMode.isActive(context)
        val result = applySmartDefaults(
            preferences = preferences,
            totalRamMiB = totalRamMiB,
            upstreamRecommendedTier = upstreamRecommendedTier,
            safeModeActive = safeMode,
        )
        AltaraSafeMode.recordLaunch(context, overridesApplied = result.appliedKeys.isNotEmpty())
        if (result.safeModeBypassed) {
            Log.w(TAG, "Safe Mode active: skipping Altara overrides (using Upstream Default)")
        } else if (result.appliedKeys.isNotEmpty()) {
            Log.i(TAG, "Applied Altara ${result.tier} defaults (ram=${totalRamMiB}MiB, upstreamTier=$upstreamRecommendedTier): ${result.appliedKeys.joinToString(", ")}")
        } else {
            Log.i(TAG, "No Altara overrides applied (tier=${result.tier}, ram=${totalRamMiB}MiB)")
        }
        return result
    }
}
