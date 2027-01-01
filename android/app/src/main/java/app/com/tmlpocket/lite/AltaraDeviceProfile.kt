package app.com.tmlpocket.lite

import android.content.Context
import android.hardware.display.DisplayManager
import android.util.Log
import android.view.Display
import app.com.tmlpocket.feature.installation.platform.GameStorage
import java.util.Locale
import kotlin.math.abs
import org.json.JSONObject

/**
 * Altara hardware profile & smart defaults for low-RAM (4-6 GB) and low-tier GPU (e.g. Mali-G57 / MT6789) devices.
 *
 * Only fills in unset / default upstream settings for the current launch without mutating saved user
 * preferences, respects explicit user selections (including explicitly choosing "default" / Follow profile
 * for managedMemoryMode), and yields completely when [AltaraSafeMode] is active.
 */
object AltaraDeviceProfile {
    private const val TAG = "tMLAltaraProfile"

    const val RAM_LOW_CEILING_MIB = 4608L   // <= 4.5 GiB (covers marketed 4 GB phones ~3.5-3.85 GiB)
    const val RAM_MID_CEILING_MIB = 6656L   // <= 6.5 GiB (covers marketed 6 GB phones ~5.4-5.85 GiB)

    // SoCs with Mali-G57 MC2 or comparable low-tier GPUs that upstream regexes may miss before EGL probe.
    private val EXTRA_LOW_TIER_SOC_REGEX = Regex("(mt6789|helio\\s*g(99|100)|mali[- ]*g57)")

    enum class Tier { LOW, MID, HIGH }

    data class EffectiveOverrides(
        val tier: Tier,
        val safeModeBypassed: Boolean,
        val appliedKeys: List<String>,
    )

    fun classify(
        totalRamMiB: Long,
        upstreamRecommendedTier: String,
        socModel: String = "",
    ): Tier {
        if (upstreamRecommendedTier.equals("low", ignoreCase = true)) return Tier.LOW
        if (socModel.isNotBlank() && EXTRA_LOW_TIER_SOC_REGEX.containsMatchIn(socModel.lowercase(Locale.ROOT))) {
            return Tier.LOW
        }
        if (totalRamMiB in 1L..RAM_LOW_CEILING_MIB) return Tier.LOW
        if (totalRamMiB in (RAM_LOW_CEILING_MIB + 1L)..RAM_MID_CEILING_MIB) return Tier.MID
        return Tier.HIGH
    }

    /**
     * Picks a low-tier FPS cap that stays a clean Swappy divisor on the display's supported modes:
     * - 45 FPS when 90 Hz is available and high refresh rate switching is allowed (e.g. Infinix Hot 50).
     * - 60 FPS on 60 Hz / 120 Hz-only displays or when high refresh rate is disabled (avoids Swappy auto-bypass).
     */
    fun selectSwappyFriendlyLowCap(
        supportedRefreshRatesHz: List<Float>,
        highRefreshRate: Boolean,
    ): Int {
        if (supportedRefreshRatesHz.isEmpty()) return 60
        val has90Hz = supportedRefreshRatesHz.any { abs(it - 90f) <= 2f }
        if (highRefreshRate && has90Hz) return 45
        val has60Or120Hz = supportedRefreshRatesHz.any { abs(it - 60f) <= 2f || abs(it - 120f) <= 2f }
        return if (has60Or120Hz) 60 else 45
    }

    /**
     * Pure logic entry point (JVM unit-testable without Android Context).
     * Applies Altara smart defaults to [preferences] in-place only when [safeModeActive] is false
     * and the user has not explicitly customized each setting.
     *
     * @param managedMemoryModeExplicit true when the user explicitly persisted `managedMemoryMode`
     *   in instance or global preferences (even if set to `"default"` / Follow profile).
     */
    fun applySmartDefaults(
        preferences: JSONObject,
        totalRamMiB: Long,
        upstreamRecommendedTier: String,
        safeModeActive: Boolean,
        socModel: String = "",
        supportedRefreshRatesHz: List<Float> = emptyList(),
        managedMemoryModeExplicit: Boolean = false,
    ): EffectiveOverrides {
        val tier = classify(totalRamMiB, upstreamRecommendedTier, socModel)
        if (safeModeActive) {
            return EffectiveOverrides(tier = tier, safeModeBypassed = true, appliedKeys = emptyList())
        }

        val applied = mutableListOf<String>()
        when (tier) {
            Tier.LOW -> {
                if (!managedMemoryModeExplicit && preferences.optString("managedMemoryMode", "default") == "default") {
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
                    val highRefresh = preferences.optBoolean("highRefreshRate", true)
                    val cap = selectSwappyFriendlyLowCap(supportedRefreshRatesHz, highRefresh)
                    preferences.put("gameFrameRateCap", cap)
                    applied += "gameFrameRateCap=$cap"
                }
            }

            Tier.MID -> {
                if (!managedMemoryModeExplicit && preferences.optString("managedMemoryMode", "default") == "default") {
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

    private fun hasExplicitManagedMemoryMode(context: Context): Boolean {
        val inInstance = runCatching {
            GameStorage(context).instances().preferences().has("managedMemoryMode")
        }.getOrDefault(false)
        if (inInstance) return true
        return runCatching {
            val raw = context.getSharedPreferences("launcher-settings", Context.MODE_PRIVATE)
                .getString("preferences", "{}") ?: "{}"
            JSONObject(raw).has("managedMemoryMode")
        }.getOrDefault(false)
    }

    private fun readDisplayRefreshRates(context: Context): List<Float> = runCatching {
        val display = context.getSystemService(DisplayManager::class.java)?.getDisplay(Display.DEFAULT_DISPLAY)
            ?: return@runCatching emptyList()
        val current = display.mode
        display.supportedModes
            .filter { it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight }
            .map { it.refreshRate }
    }.getOrDefault(emptyList())

    fun applyForLaunch(
        context: Context,
        preferences: JSONObject,
        upstreamRecommendedTier: String,
        totalRamMiB: Long,
        socModel: String = "",
    ): EffectiveOverrides {
        val safeMode = AltaraSafeMode.isActive(context)
        val rates = readDisplayRefreshRates(context)
        val explicitGc = hasExplicitManagedMemoryMode(context)
        val result = applySmartDefaults(
            preferences = preferences,
            totalRamMiB = totalRamMiB,
            upstreamRecommendedTier = upstreamRecommendedTier,
            safeModeActive = safeMode,
            socModel = socModel,
            supportedRefreshRatesHz = rates,
            managedMemoryModeExplicit = explicitGc,
        )
        AltaraSafeMode.recordLaunch(context, overridesApplied = result.appliedKeys.isNotEmpty())
        if (result.safeModeBypassed) {
            Log.w(TAG, "Safe Mode active: skipping Altara overrides (using Upstream Default)")
        } else if (result.appliedKeys.isNotEmpty()) {
            Log.i(TAG, "Applied Altara ${result.tier} defaults (soc=$socModel, ram=${totalRamMiB}MiB, upstreamTier=$upstreamRecommendedTier, explicitGc=$explicitGc, rates=$rates): ${result.appliedKeys.joinToString(", ")}")
        } else {
            Log.i(TAG, "No Altara overrides applied (tier=${result.tier}, soc=$socModel, ram=${totalRamMiB}MiB, explicitGc=$explicitGc)")
        }
        return result
    }
}
