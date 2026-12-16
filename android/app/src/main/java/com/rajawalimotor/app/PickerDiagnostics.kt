package com.rajawalimotor.app

import android.content.Context

/**
 * Temporary breadcrumb for the "app returns to the start screen after
 * picking a file" report. It records which process launched the system
 * picker and tells MainActivity.onCreate whether that launch was
 * interrupted by a process kill or by an activity re-creation.
 * Safe to remove once the cause is known.
 */
object PickerDiagnostics {
    private const val PREFS = "picker_diagnostics"
    private const val KEY_LAUNCHED_PROCESS = "launched_process"
    private const val KEY_RESULT_SEEN = "result_seen"

    // Differs between process lifetimes: a kill + restart gives a new value.
    private val processId: Long = System.currentTimeMillis()

    fun onPickerLaunched(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_LAUNCHED_PROCESS, processId)
            .putBoolean(KEY_RESULT_SEEN, false)
            .commit()
    }

    fun onPickerResult(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_RESULT_SEEN, true)
            .commit()
    }

    /**
     * Call from onCreate. Returns a message when the activity is being
     * created while a picker launch is still waiting for its result.
     */
    fun describeInterruptedPick(context: Context): String? {
        val prefs = context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val launched = prefs.getLong(KEY_LAUNCHED_PROCESS, 0L)
        if (launched == 0L || prefs.getBoolean(KEY_RESULT_SEEN, true)) return null
        prefs.edit().putLong(KEY_LAUNCHED_PROCESS, 0L).commit()
        return if (launched == processId) {
            "Diagnostik: layar dibuat ulang saat memilih file (proses sama)."
        } else {
            "Diagnostik: proses aplikasi dimatikan sistem saat memilih file."
        }
    }
}
