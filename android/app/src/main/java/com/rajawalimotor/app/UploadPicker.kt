package com.rajawalimotor.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Central, process-death-proof store for picked upload files.
 *
 * The actual SAF picker is launched from [MainActivity] (registered before
 * `setContent` in every process), so the ActivityResultRegistry key always
 * exists when the system returns the result — even if the app process was
 * killed while the picker was in the foreground and even if the requesting
 * screen is not composed yet at restore time. Results are persisted in
 * SharedPreferences (uri string + persistable permission taken centrally),
 * and screens simply re-observe their key wherever they are in navigation.
 */
class UploadSelections(context: Context) {

    // Retained (application context only) so clear()/set() can release
    // persistable URI permissions taken for picked files.
    private val appContext: Context = context.applicationContext

    private val prefs = appContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    private val _selections = MutableStateFlow<Map<String, String>>(
        prefs.all.entries
            .filter { it.value is String }
            .associate { it.key to (it.value as String) }
    )
    val selections: StateFlow<Map<String, String>> = _selections.asStateFlow()

    // Stable per-key flows so `observe(key)` returns the same StateFlow
    // instance for a given key and carries the current value synchronously
    // (no flash of null on first composition after process death).
    private val observed = mutableMapOf<String, MutableStateFlow<String?>>()

    @Synchronized
    fun observe(key: String): StateFlow<String?> =
        observed.getOrPut(key) { MutableStateFlow(_selections.value[key]) }

    fun set(key: String, uriString: String) {
        // commit() (synchronous) instead of apply(): if the process is
        // killed right after a pick, apply()'s queued disk write can be
        // lost and the picked file silently disappears on restore.
        val previous = _selections.value[key]
        prefs.edit().putString(key, uriString).commit()
        _selections.value = _selections.value + (key to uriString)
        synchronized(observed) { observed[key]?.value = uriString }
        if (previous != null && previous != uriString) {
            releasePersistablePermission(previous)
        }
    }

    fun clear(key: String) {
        val previous = _selections.value[key] ?: prefs.getString(key, null)
        prefs.edit().remove(key).commit()
        _selections.value = _selections.value - key
        synchronized(observed) { observed[key]?.value = null }
        // Return the persistable grant so grants do not accumulate toward
        // the system limit (~512 per app). Only SAF picker URIs can hold
        // such a grant; for FileProvider camera URIs (also content://) the
        // release attempt simply throws IllegalArgumentException, caught
        // inside releasePersistablePermission as a harmless no-op.
        previous?.let(::releasePersistablePermission)
    }

    private fun releasePersistablePermission(uriString: String) {
        val uri = try {
            Uri.parse(uriString)
        } catch (_: Exception) {
            return
        }
        if (uri.scheme != "content") return
        try {
            appContext.contentResolver.releasePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (error: SecurityException) {
            Log.w("UploadPicker", "Could not release persistable permission for $uriString.", error)
        } catch (error: IllegalArgumentException) {
            Log.w("UploadPicker", "No persistable permission to release for $uriString.", error)
        }
    }

    fun pendingKey(): String? = prefs.getString(PENDING_KEY, null)

    /**
     * True when the pending key was written by THIS process lifetime, i.e. a
     * picker result may still be delivered to it. A key left behind by a
     * process the system killed can never get its result once the task was
     * removed, so it must not block the next launch.
     */
    fun isPendingFromThisProcess(): Boolean =
        pendingKey() != null && prefs.getString(PENDING_PROCESS_KEY, null) == processToken

    fun setPendingKey(key: String?) {
        val editor = prefs.edit()
        if (key == null) {
            editor.remove(PENDING_KEY).remove(PENDING_PROCESS_KEY)
        } else {
            editor.putString(PENDING_KEY, key).putString(PENDING_PROCESS_KEY, processToken)
        }
        // commit(): the pending key must be on disk before the picker
        // launches, otherwise a process death in between loses which
        // upload slot the returning result belongs to.
        editor.commit()
    }

    @Composable
    fun rememberSelection(key: String): State<String?> = observe(key).collectAsState()

    companion object {
        private const val PREFS_NAME = "upload_picker_selections"
        private const val PENDING_KEY = "__pending_key"
        private const val PENDING_PROCESS_KEY = "__pending_process"

        // Identifies this process lifetime: a kill + restart gives a new
        // token, so a pending key from a dead process is recognisable.
        private val processToken: String = java.util.UUID.randomUUID().toString()

        /** True while a picker launch is waiting for its result. */
        fun hasPendingPicker(context: Context): Boolean =
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(PENDING_KEY, null) != null
    }
}

/**
 * Holder for the Activity-rooted picker launch action. [MainActivity] fills
 * in [launchAction] with a lambda that records the pending key and drives
 * the centrally registered launcher; screens only call [launch].
 */
class UploadPickerLauncherHolder {
    var launchAction: ((key: String, mimeTypes: Array<String>) -> Unit)? = null

    // Single pending-key slot: only one picker launch may be in flight at
    // a time. A second launch while one is pending is ignored instead of
    // overwriting the pending key and misattributing the first result.
    @Volatile
    private var inFlightKey: String? = null

    val isLaunchInFlight: Boolean
        get() = inFlightKey != null

    fun markLaunchFinished() {
        inFlightKey = null
    }

    fun launch(key: String, mimeTypes: Array<String>) {
        val action = launchAction
        if (action == null) {
            Log.e("UploadPicker", "No launch action installed; cannot open picker for key=$key.")
            return
        }
        synchronized(this) {
            val pending = inFlightKey
            if (pending != null) {
                Log.w(
                    "UploadPicker",
                    "Picker launch for key=$key ignored; a launch for key=$pending is already in flight."
                )
                return
            }
            inFlightKey = key
        }
        try {
            action(key, mimeTypes)
        } catch (error: Exception) {
            synchronized(this) { inFlightKey = null }
            throw error
        }
    }
}

val LocalUploadSelections = compositionLocalOf<UploadSelections> {
    error("UploadSelections not provided. MainActivity must wrap content in CompositionLocalProvider.")
}

val LocalUploadLauncher = compositionLocalOf<UploadPickerLauncherHolder> {
    error("UploadPickerLauncherHolder not provided. MainActivity must wrap content in CompositionLocalProvider.")
}
