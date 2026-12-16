package dev.omalauncher.storage

import android.Manifest
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.annotation.RequiresApi
import dev.omalauncher.system.declares
import java.io.File

/**
 * Android shows an app without the storage permission only the files it made in shared storage itself, and lets it
 * make them only where they belong (any file in Download and Documents, pictures in Pictures and DCIM, …). Android 10
 * gives it no path into it at all.
 *
 * The foss flavor declares [Manifest.permission.MANAGE_EXTERNAL_STORAGE]: once the user allows all-files access,
 * Linux sees the real phone storage at [GUEST] (read and write), as Termux does. The play flavor never declares it.
 */
object PhoneStorage {
    /** Where Linux sees it, as Termux and Android's own shell do: a guest path, not Android's. */
    @SuppressLint("SdCardPath")
    const val GUEST = "/sdcard"

    fun supported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R

    /** Whether this build can ask for all-files access (foss only). */
    fun offered(context: Context): Boolean =
        supported() && context.declares(Manifest.permission.MANAGE_EXTERNAL_STORAGE)

    /** Whether Linux has full shared-storage access. Can change while the launcher is away, in Android's settings. */
    fun granted(): Boolean = supported() && Environment.isExternalStorageManager()

    /** The storage itself, /storage/emulated/0 for the phone's owner. */
    val root: File get() = Environment.getExternalStorageDirectory()

    /** Opens Android's switch for it, the launcher's own; failing that (some ROMs), the list of every app's. */
    @RequiresApi(Build.VERSION_CODES.R)
    fun openSettings(context: Context) {
        val own = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.fromParts("package", context.packageName, null))
        val all = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
        for (intent in listOf(own, all)) {
            try {
                return context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (_: ActivityNotFoundException) {
            }
        }
    }
}
