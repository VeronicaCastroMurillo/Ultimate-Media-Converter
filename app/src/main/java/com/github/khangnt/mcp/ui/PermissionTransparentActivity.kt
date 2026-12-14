package com.github.khangnt.mcp.ui

import android.app.PendingIntent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.IntentCompat
import com.github.khangnt.mcp.R
import com.github.khangnt.mcp.util.allFilesAccessSettingsIntent
import com.github.khangnt.mcp.util.appPermissions
import com.github.khangnt.mcp.util.catchAll
import com.github.khangnt.mcp.util.hasWriteStoragePermission
import com.github.khangnt.mcp.util.storageAccessUsesSettingsScreen
import com.github.khangnt.mcp.util.toast

/**
 * Created by Khang NT on 1/7/18.
 * Email: khang.neon.1997@gmail.com
 */

const val EXTRA_PENDING_INTENT = "PermissionTransparentActivity.PendingIntent"
const val EXTRA_DENIED_MESSAGE = "PermissionTransparentActivity.DeniedMessage"

class PermissionTransparentActivity : BaseActivity() {

    private var pendingIntent: PendingIntent? = null
    private var permissionDeniedMess: String? = null

    private val requestPermissions =
            registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
                onPermissionResult()
            }

    private val openAllFilesAccessSettings =
            registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
                onPermissionResult()
            }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingIntent = IntentCompat.getParcelableExtra(intent, EXTRA_PENDING_INTENT, PendingIntent::class.java)
        permissionDeniedMess = intent.getStringExtra(EXTRA_DENIED_MESSAGE)

        if (pendingIntent === null) {
            finish()
            return
        }

        if (hasWriteStoragePermission(this)) {
            catchAll { pendingIntent?.send() }
            finish()
            return
        }

        if (savedInstanceState == null) {
            if (storageAccessUsesSettingsScreen) {
                openAllFilesAccessSettings.launch(allFilesAccessSettingsIntent(this))
            } else {
                requestPermissions.launch(appPermissions)
            }
        }
    }

    private fun onPermissionResult() {
        if (hasWriteStoragePermission(this)) {
            catchAll { pendingIntent?.send() }
        } else {
            toast(permissionDeniedMess ?: getString(R.string.permission_not_granted), Toast.LENGTH_LONG)
        }
        finish()
    }
}
