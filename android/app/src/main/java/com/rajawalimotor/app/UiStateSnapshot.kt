package com.rajawalimotor.app

import android.content.Context
import android.os.Bundle
import android.os.Parcel
import android.util.Log
import java.io.File

/**
 * Disk copy of the activity's saved-instance-state Bundle, written only while
 * a system picker is open.
 *
 * Some phones (Infinix/XOS, Tecno, Xiaomi, ...) remove the whole app task
 * while another app (the picker) is in front. Android then gives the next
 * launch a null savedInstanceState, so every rememberSaveable (open dialogs,
 * typed notes, selected payment method, booking draft, ...) is lost and the
 * app looks like it "went back to the start screen".
 *
 * The Bundle that Compose already builds for rememberSaveable is parceled to
 * a file in onSaveInstanceState and handed to super.onCreate on the next
 * fresh launch, so the screen comes back as it was.
 */
object UiStateSnapshot {
    private const val TAG = "UiStateSnapshot"
    private const val FILE_NAME = "ui_state_snapshot.bin"
    private const val PREFS = "ui_state_snapshot"
    private const val KEY_SAVED_AT = "saved_at"
    private const val KEY_VERSION = "version_code"
    private const val MAX_AGE_MS = 6L * 60L * 60L * 1000L
    private const val MAX_BYTES = 1_000_000

    // ComponentActivity stores ActivityResultRegistry state under this key.
    // A new process cannot receive the old picker result, so drop it.
    private const val ACTIVITY_RESULT_KEY = "android:support:activity-result"

    fun save(context: Context, state: Bundle) {
        val app = context.applicationContext
        val parcel = Parcel.obtain()
        try {
            parcel.writeBundle(state)
            val bytes = parcel.marshall()
            if (bytes.size > MAX_BYTES) {
                Log.w(TAG, "State too large (${bytes.size} bytes); snapshot skipped.")
                return
            }
            File(app.filesDir, FILE_NAME).writeBytes(bytes)
            app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putLong(KEY_SAVED_AT, System.currentTimeMillis())
                .putInt(KEY_VERSION, BuildConfig.VERSION_CODE)
                .commit()
        } catch (error: Exception) {
            Log.w(TAG, "Could not write UI snapshot.", error)
        } finally {
            parcel.recycle()
        }
    }

    /** Returns the saved Bundle once, or null if none/too old/other version. */
    fun load(context: Context): Bundle? {
        val app = context.applicationContext
        val file = File(app.filesDir, FILE_NAME)
        if (!file.exists()) return null
        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val age = System.currentTimeMillis() - prefs.getLong(KEY_SAVED_AT, 0L)
        val sameVersion = prefs.getInt(KEY_VERSION, -1) == BuildConfig.VERSION_CODE
        if (age < 0L || age > MAX_AGE_MS || !sameVersion) {
            clear(app)
            return null
        }
        val parcel = Parcel.obtain()
        return try {
            val bytes = file.readBytes()
            parcel.unmarshall(bytes, 0, bytes.size)
            parcel.setDataPosition(0)
            parcel.readBundle(UiStateSnapshot::class.java.classLoader)?.also {
                it.remove(ACTIVITY_RESULT_KEY)
            }
        } catch (error: Exception) {
            Log.w(TAG, "Could not read UI snapshot; starting fresh.", error)
            null
        } finally {
            parcel.recycle()
            clear(app)
        }
    }

    fun clear(context: Context) {
        val app = context.applicationContext
        File(app.filesDir, FILE_NAME).delete()
        app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().commit()
    }
}
