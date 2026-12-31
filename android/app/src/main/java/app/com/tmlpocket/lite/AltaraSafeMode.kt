package app.com.tmlpocket.lite

import android.content.Context
import android.util.Log
import java.io.File
import org.json.JSONObject

/**
 * Automatic Safe Mode (rollback to Upstream Default) for tML Pocket Altara.
 *
 * Tracks consecutive early crashes (before first frame or within [EARLY_CRASH_WINDOW_MS] of launch)
 * while Altara smart defaults are active. Reaching [MAX_CONSECUTIVE_EARLY_CRASHES] automatically
 * enables Safe Mode so subsequent launches run with zero Altara overrides.
 *
 * Stored as a small JSON file under `filesDir/altara/safe-mode.json` so both the launcher process
 * and `:game` process read consistent state without cross-process SharedPreferences issues.
 */
object AltaraSafeMode {
    private const val TAG = "tMLAltaraSafeMode"
    const val EARLY_CRASH_WINDOW_MS = 60_000L
    const val MAX_CONSECUTIVE_EARLY_CRASHES = 2

    data class State(
        val safeModeActive: Boolean = false,
        val consecutiveEarlyCrashes: Int = 0,
        val lastLaunchUsedOverrides: Boolean = false,
        val reason: String = "",
    ) {
        fun toJson(): JSONObject = JSONObject()
            .put("safeModeActive", safeModeActive)
            .put("consecutiveEarlyCrashes", consecutiveEarlyCrashes)
            .put("lastLaunchUsedOverrides", lastLaunchUsedOverrides)
            .put("reason", reason)

        companion object {
            fun fromJson(json: JSONObject): State = State(
                safeModeActive = json.optBoolean("safeModeActive", false),
                consecutiveEarlyCrashes = json.optInt("consecutiveEarlyCrashes", 0).coerceAtLeast(0),
                lastLaunchUsedOverrides = json.optBoolean("lastLaunchUsedOverrides", false),
                reason = json.optString("reason", ""),
            )
        }
    }

    fun onLaunch(current: State, overridesApplied: Boolean): State =
        current.copy(lastLaunchUsedOverrides = overridesApplied)

    fun onStableExit(current: State): State =
        current.copy(consecutiveEarlyCrashes = 0, lastLaunchUsedOverrides = false)

    fun onCrashExit(
        current: State,
        launchStartedMs: Long?,
        hadFirstFrame: Boolean,
        nowMs: Long,
    ): State {
        if (!current.lastLaunchUsedOverrides || current.safeModeActive) {
            return current.copy(lastLaunchUsedOverrides = false)
        }
        val elapsedMs = if (launchStartedMs != null && nowMs >= launchStartedMs) nowMs - launchStartedMs else 0L
        val isEarlyCrash = !hadFirstFrame || elapsedMs < EARLY_CRASH_WINDOW_MS
        if (!isEarlyCrash) {
            return current.copy(consecutiveEarlyCrashes = 0, lastLaunchUsedOverrides = false)
        }
        val nextCount = current.consecutiveEarlyCrashes + 1
        val triggerSafeMode = nextCount >= MAX_CONSECUTIVE_EARLY_CRASHES
        return current.copy(
            safeModeActive = triggerSafeMode,
            consecutiveEarlyCrashes = nextCount,
            lastLaunchUsedOverrides = false,
            reason = if (triggerSafeMode) {
                "Auto-reverted to Upstream Default after $nextCount consecutive early crashes"
            } else {
                current.reason
            },
        )
    }

    fun onClear(current: State): State = State()

    private fun stateFile(context: Context): File = File(File(context.filesDir, "altara"), "safe-mode.json")

    fun readState(file: File): State = runCatching {
        if (!file.isFile) State() else State.fromJson(JSONObject(file.readText()))
    }.getOrDefault(State())

    fun writeState(file: File, state: State) {
        runCatching {
            file.parentFile?.mkdirs()
            val tmp = File(file.parentFile, "${file.name}.tmp")
            tmp.writeText(state.toJson().toString())
            if (!tmp.renameTo(file)) {
                file.writeText(state.toJson().toString())
                tmp.delete()
            }
        }.onFailure { Log.w(TAG, "Failed to persist Altara Safe Mode state", it) }
    }

    fun isActive(context: Context): Boolean = readState(stateFile(context)).safeModeActive

    fun recordLaunch(context: Context, overridesApplied: Boolean) {
        val file = stateFile(context)
        writeState(file, onLaunch(readState(file), overridesApplied))
    }

    fun recordStableExit(context: Context) {
        val file = stateFile(context)
        val current = readState(file)
        if (current.consecutiveEarlyCrashes > 0 || current.lastLaunchUsedOverrides) {
            writeState(file, onStableExit(current))
        }
    }

    fun recordCrashExit(
        context: Context,
        launchStartedMs: Long?,
        hadFirstFrame: Boolean,
        nowMs: Long = System.currentTimeMillis(),
    ): State {
        val file = stateFile(context)
        val updated = onCrashExit(readState(file), launchStartedMs, hadFirstFrame, nowMs)
        writeState(file, updated)
        if (updated.safeModeActive) {
            Log.w(TAG, updated.reason)
        }
        return updated
    }

    fun clear(context: Context) {
        writeState(stateFile(context), onClear(readState(stateFile(context))))
    }
}
