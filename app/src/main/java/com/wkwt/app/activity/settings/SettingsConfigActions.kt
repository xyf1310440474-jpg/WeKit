package com.wkwt.app.activity.settings

import android.content.Context
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import com.wkwt.app.R
import com.wkwt.app.activity.TransparentActivity
import com.wkwt.app.i18n.localizedString
import com.wkwt.app.utils.HostInfo
import com.wkwt.app.utils.WeLogger
import com.wkwt.app.utils.android.showToastSuspend
import com.wkwt.app.utils.restartHost
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Shared configuration I/O used by both settings engines. */
object SettingsConfigActions {
    fun export(platformContext: Context) {
        TransparentActivity.launch(platformContext) {
            val exportLauncher =
                registerForActivityResult(
                    ActivityResultContracts.CreateDocument("application/zip"),
                ) { uri ->
                    if (uri == null) {
                        finish()
                        return@registerForActivityResult
                    }
                    lifecycleScope.launch(Dispatchers.IO) {
                        val temporary =
                            File(
                                platformContext.cacheDir,
                                ".wkwt-export-${UUID.randomUUID()}.wkwtbackup",
                            )
                        val result = runCatching {
                            BackupCoordinator.create(platformContext, temporary)
                            platformContext.contentResolver.openOutputStream(uri, "w")!!.use {
                                output ->
                                temporary.inputStream().use { it.copyTo(output) }
                            }
                        }
                        result.exceptionOrNull()?.let {
                            showToastSuspend(localizedString(R.string.config_export_failed))
                            WeLogger.e("BackupCoordinator", "failed to export backup", it)
                        }
                        if (result.isSuccess) {
                            showToastSuspend(localizedString(R.string.config_export_success))
                        }
                        temporary.delete()
                        withContext(Dispatchers.Main) { finish() }
                    }
                }
            exportLauncher.launch("wkwt_backup.wkwtbackup")
        }
    }

    fun importFromDocument(platformContext: Context) {
        TransparentActivity.launch(platformContext) {
            val importLauncher =
                registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                    if (uri == null) {
                        finish()
                        return@registerForActivityResult
                    }
                    lifecycleScope.launch(Dispatchers.IO) {
                        val temporary =
                            File(
                                platformContext.cacheDir,
                                ".wkwt-import-${UUID.randomUUID()}.wkwtbackup",
                            )
                        val result = runCatching {
                            platformContext.contentResolver.openInputStream(uri)!!.use { input ->
                                temporary.outputStream().use { output -> input.copyTo(output) }
                            }
                            // Preserve a complete rollback point before replacing any live file.
                            BackupCoordinator.createPreImportBackup(platformContext)
                            BackupCoordinator.import(platformContext, temporary)
                        }
                        result.exceptionOrNull()?.let {
                            showToastSuspend(localizedString(R.string.config_import_failed))
                            WeLogger.e("BackupCoordinator", "failed to import backup", it)
                        }
                        if (result.isSuccess) {
                            showToastSuspend(localizedString(R.string.config_import_success))
                        }
                        temporary.delete()
                        withContext(Dispatchers.Main) {
                            finish()
                            if (result.isSuccess) BackupCoordinator.restartAfterImport()
                        }
                    }
                }
            importLauncher.launch(
                arrayOf("application/zip", "application/octet-stream", "application/x-wkwtbackup"),
            )
        }
    }

    fun clear() {
        BackupCoordinator.clearAll(HostInfo.application)
    }

    fun clearAndRestart() {
        clear()
        restartHost()
    }
}
