package com.wkwt.app.features.items.system

import android.content.Context
import androidx.compose.material3.Text
import androidx.compose.ui.res.stringResource
import com.wkwt.app.R
import com.wkwt.app.ui.content.AlertDialogContent
import com.wkwt.app.ui.content.TextButton
import com.wkwt.app.ui.utils.showComposeDialog
import com.wkwt.app.utils.WeLogger
import com.wkwt.app.utils.fs.KnownPaths
import kotlin.io.path.deleteIfExists
import kotlin.io.path.div
import kotlin.io.path.exists
import kotlin.io.path.writeText

/** 模块级「安全模式」开关 */
object SafeMode {
    private const val TAG = "SafeMode"
    private val flagFile = KnownPaths.moduleRoot / "safe_mode.flag"

    val isEnabled: Boolean
        get() = flagFile.exists()

    fun showEnableConfirmDialog(context: Context, onConfirmed: () -> Unit) {
        showComposeDialog(context) {
            AlertDialogContent(
                title = { Text(stringResource(R.string.system_safe_mode_enable_title)) },
                text = { Text(stringResource(R.string.system_safe_mode_enable_message)) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onDismiss()
                            onConfirmed()
                        },
                    ) {
                        Text(stringResource(R.string.system_safe_mode_enable))
                    }
                },
                dismissButton = {
                    TextButton(onDismiss) { Text(stringResource(R.string.dialog_cancel)) }
                },
            )
        }
    }

    fun setEnabled(enabled: Boolean) {
        if (enabled) {
            runCatching {
                flagFile.writeText("")
            }
                .onFailure {
                    WeLogger.e(TAG, "failed to create safe mode flag", it)
                }
        } else {
            runCatching { flagFile.deleteIfExists() }
                .onFailure {
                    WeLogger.e(TAG, "failed to delete safe mode flag", it)
                }
        }
        WeLogger.i(TAG, "safe mode flag ${if (enabled) "created" else "deleted"}: $flagFile")
    }
}
