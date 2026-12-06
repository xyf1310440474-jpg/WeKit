package com.wkwt.app.utils

import android.net.Uri
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import com.wkwt.app.BuildConfig
import com.wkwt.app.R
import com.wkwt.app.i18n.localizedString
import com.wkwt.app.utils.android.showToast

/**
 * Registers the file-picker and save-file launchers that drive the "decompile BeanShell snapshot"
 * flow and returns the launcher that opens the input file picker. Launch it with a MIME filter such
 * as all-types to start.
 *
 * Must be called before the host activity reaches the STARTED state, i.e. during property init or
 * `onCreate`.
 *
 * @param onFinished invoked at every terminal point of the flow (selection cancelled, decompile
 *   error, save done or cancelled). Defaults to a no-op; a transient host such as
 *   [com.wkwt.app.activity.TransparentActivity] can pass `{ finish() }` to dismiss itself once
 *   the flow ends.
 */
fun ComponentActivity.registerBshSnapshotDecompileLaunchers(
    onFinished: () -> Unit = {},
): ActivityResultLauncher<String> {
    var pendingResult: String? = null

    val saveFileLauncher =
        registerForActivityResult(
            ActivityResultContracts.CreateDocument("text/plain"),
        ) { uri: Uri? ->
            if (uri != null) {
                val text = pendingResult
                if (text != null) {
                    contentResolver.openOutputStream(uri)?.use { outputStream ->
                        outputStream.write(text.toByteArray())
                        showToast(localizedString(R.string.noncompose_bsh_saved, uri))
                    }
                }
                pendingResult = null
            }
            onFinished()
        }

    return registerForActivityResult(
        ActivityResultContracts.GetContent(),
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                Log.i(BuildConfig.TAG, "file $uri chosen")
                contentResolver.openInputStream(uri)?.use { inputStream ->
                    Log.i(BuildConfig.TAG, "decompiling file...")
                    val result = BshSnapshotDecompiler.decompileStream(inputStream).trim()
                    Log.i(BuildConfig.TAG, "decompiled successfully (${result.length} chars)")
                    if (result.isEmpty()) {
                        showToast(localizedString(R.string.noncompose_bsh_empty_result))
                        onFinished()
                        return@use
                    }
                    pendingResult = result
                    val inputName = uri.lastPathSegment?.substringBeforeLast(".") ?: "decompiled"
                    saveFileLauncher.launch("$inputName.java")
                }
            } catch (ex: Exception) {
                Log.e(BuildConfig.TAG, "exception thrown", ex)
                showToast(
                    localizedString(
                        R.string.noncompose_bsh_error,
                        ex.message ?: ex.javaClass.simpleName,
                    ),
                )
                onFinished()
            }
        } else {
            showToast(localizedString(R.string.noncompose_bsh_selection_cancelled))
            onFinished()
        }
    }
}
