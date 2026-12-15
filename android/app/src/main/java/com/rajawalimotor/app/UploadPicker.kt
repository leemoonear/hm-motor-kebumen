package com.rajawalimotor.app

import android.content.Context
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

    private val prefs = context.applicationContext.getSharedPreferences(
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
        prefs.edit().putString(key, uriString).apply()
        _selections.value = _selections.value + (key to uriString)
        synchronized(observed) { observed[key]?.value = uriString }
    }

    fun clear(key: String) {
        prefs.edit().remove(key).apply()
        _selections.value = _selections.value - key
        synchronized(observed) { observed[key]?.value = null }
    }

    fun pendingKey(): String? = prefs.getString(PENDING_KEY, null)

    fun setPendingKey(key: String?) {
        val editor = prefs.edit()
        if (key == null) editor.remove(PENDING_KEY) else editor.putString(PENDING_KEY, key)
        editor.apply()
    }

    @Composable
    fun rememberSelection(key: String): State<String?> = observe(key).collectAsState()

    private companion object {
        const val PREFS_NAME = "upload_picker_selections"
        const val PENDING_KEY = "__pending_key"
    }
}

/**
 * Holder for the Activity-rooted picker launch action. [MainActivity] fills
 * in [launchAction] with a lambda that records the pending key and drives
 * the centrally registered launcher; screens only call [launch].
 */
class UploadPickerLauncherHolder {
    var launchAction: ((key: String, mimeTypes: Array<String>) -> Unit)? = null

    fun launch(key: String, mimeTypes: Array<String>) {
        val action = launchAction
        if (action == null) {
            Log.e("UploadPicker", "No launch action installed; cannot open picker for key=$key.")
            return
        }
        action(key, mimeTypes)
    }
}

val LocalUploadSelections = compositionLocalOf<UploadSelections> {
    error("UploadSelections not provided. MainActivity must wrap content in CompositionLocalProvider.")
}

val LocalUploadLauncher = compositionLocalOf<UploadPickerLauncherHolder> {
    error("UploadPickerLauncherHolder not provided. MainActivity must wrap content in CompositionLocalProvider.")
}
