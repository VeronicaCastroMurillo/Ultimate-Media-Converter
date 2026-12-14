package com.github.khangnt.mcp.util

import android.Manifest.permission.READ_EXTERNAL_STORAGE
import android.Manifest.permission.WRITE_EXTERNAL_STORAGE
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.ContextCompat

/**
 * Created by Khang NT on 1/7/18.
 * Email: khang.neon.1997@gmail.com
 */

val appPermissions = arrayOf(WRITE_EXTERNAL_STORAGE, READ_EXTERNAL_STORAGE)

/**
 * Android 11+ never grants WRITE_EXTERNAL_STORAGE, so there storage access means "All files access"
 * (MANAGE_EXTERNAL_STORAGE). Older versions still use the runtime permissions.
 */
fun hasWriteStoragePermission(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            appPermissions.all { ContextCompat.checkSelfPermission(context, it) == PERMISSION_GRANTED }
        }

/** True when storage access is granted from a system settings screen instead of a runtime dialog. */
val storageAccessUsesSettingsScreen: Boolean
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R

/** Settings screen where the user grants "All files access" to this app (Android 11+). */
fun allFilesAccessSettingsIntent(context: Context): Intent {
    val appSpecific = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
            Uri.parse("package:${context.packageName}"))
    return if (appSpecific.resolveActivity(context.packageManager) != null) {
        appSpecific
    } else {
        Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
    }
}
