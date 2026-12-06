package com.wkwt.app.features.items.chat.panel

import android.content.Context
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.lifecycleScope
import com.wkwt.app.R
import com.wkwt.app.activity.TransparentActivity
import com.wkwt.app.features.api.core.WeMessageApi
import com.wkwt.app.i18n.localizedString
import com.wkwt.app.ui.content.AlertDialogContent
import com.wkwt.app.ui.content.TextButton
import com.wkwt.app.ui.utils.showComposeDialog
import com.wkwt.app.utils.AudioUtils
import com.wkwt.app.utils.MediaFileTypeDetector
import com.wkwt.app.utils.android.showToast
import com.wkwt.app.utils.android.showToastSuspend
import com.wkwt.app.utils.coerceToInt
import java.util.UUID
import kotlin.io.path.absolutePathString
import kotlin.io.path.deleteIfExists
import kotlin.io.path.div
import kotlin.io.path.outputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Opens a system file picker to select an audio file and send it as a WeChat voice message.
 *
 * Extracted from [com.wkwt.app.features.api.ui.WeChatInputBarMenuApi] so that
 * [com.wkwt.app.features.items.chat.VoicePanel] can offer the same escape-hatch without
 * duplicating the logic.
 */
fun selectAndSendVoice(context: Context, currentConv: String) {
    TransparentActivity.launch(context) {
        val importLauncher =
            registerForActivityResult(
                ActivityResultContracts.OpenDocument(),
            ) { uri ->
                if (uri == null) {
                    finish()
                    return@registerForActivityResult
                }

                lifecycleScope.launch(Dispatchers.IO) {
                    val tempPath = PanelPaths.panelCacheDir / "picked-${UUID.randomUUID()}.bin"
                    val prepareResult = runCatching {
                        contentResolver.openInputStream(uri)?.use { input ->
                            tempPath.outputStream().use(input::copyTo)
                        }
                            ?: error(
                                localizedString(R.string.chat_voice_file_read_selected_failed),
                            )
                        val format =
                            MediaFileTypeDetector.detectAudio(tempPath)
                                ?: error(
                                    localizedString(
                                        R.string.chat_voice_file_unsupported_format,
                                    ),
                                )
                        val directSource =
                            format == MediaFileTypeDetector.AudioFormat.SILK ||
                                format == MediaFileTypeDetector.AudioFormat.AMR
                        Triple(
                            directSource,
                            AudioUtils.getDurationMs(tempPath.absolutePathString()),
                            tempPath,
                        )
                    }
                    if (prepareResult.isFailure) {
                        tempPath.deleteIfExists()
                        withContext(Dispatchers.Main) {
                            finish()
                            showToast(
                                prepareResult.exceptionOrNull()?.message
                                    ?: localizedString(R.string.chat_voice_file_read_failed),
                            )
                        }
                        return@launch
                    }
                    val (isSilk, durationMs) = prepareResult.getOrThrow()
                    showToastSuspend(localizedString(R.string.chat_voice_file_ready))

                    withContext(Dispatchers.Main) {
                        finish()
                        showComposeDialog(context) {
                            DisposableEffect(tempPath) {
                                onDispose { tempPath.deleteIfExists() }
                            }
                            var durationInput by remember { mutableStateOf(durationMs.toString()) }
                            AlertDialogContent(
                                title = {
                                    Text(stringResource(R.string.chat_voice_file_send_title))
                                },
                                text = {
                                    TextField(
                                        value = durationInput,
                                        onValueChange = {
                                            durationInput = it.filter { c -> c.isDigit() }
                                        },
                                        label = {
                                            Text(
                                                stringResource(
                                                    R.string.chat_voice_file_duration_ms,
                                                ),
                                            )
                                        },
                                    )
                                },
                                dismissButton = {
                                    TextButton(
                                        {
                                            tempPath.deleteIfExists()
                                            onDismiss()
                                        },
                                    ) {
                                        Text(stringResource(R.string.dialog_cancel))
                                    }
                                },
                                confirmButton = {
                                    TextButton(
                                        onClick = {
                                            val durMs = durationInput.toLongOrNull()
                                            if (durMs == null) {
                                                showToast(
                                                    localizedString(
                                                        R.string.chat_voice_file_invalid_duration,
                                                    ),
                                                )
                                                return@TextButton
                                            }

                                            val tempSilkPath =
                                                PanelPaths.panelCacheDir /
                                                    "picked-${UUID.randomUUID()}.silk"
                                            val success =
                                                try {
                                                    if (isSilk) {
                                                        showToast(
                                                            localizedString(
                                                                R.string
                                                                    .chat_voice_file_sending_silk,
                                                            ),
                                                        )
                                                        WeMessageApi.sendVoice(
                                                            currentConv,
                                                            tempPath.absolutePathString(),
                                                            durMs.coerceToInt(),
                                                        )
                                                    } else {
                                                        showToast(
                                                            localizedString(
                                                                R.string
                                                                    .chat_voice_file_converting_silk,
                                                            ),
                                                        )
                                                        if (
                                                            AudioUtils.anyToSilk(
                                                                tempPath.absolutePathString(),
                                                                tempSilkPath.absolutePathString(),
                                                            )
                                                        ) {
                                                            WeMessageApi.sendVoice(
                                                                currentConv,
                                                                tempSilkPath.absolutePathString(),
                                                                durMs.coerceToInt(),
                                                            )
                                                        } else {
                                                            showToast(
                                                                localizedString(
                                                                    R.string
                                                                        .chat_voice_file_conversion_failed,
                                                                ),
                                                            )
                                                            false
                                                        }
                                                    }
                                                } finally {
                                                    tempSilkPath.deleteIfExists()
                                                    tempPath.deleteIfExists()
                                                }
                                            showToast(
                                                localizedString(
                                                    if (success) {
                                                        R.string.chat_voice_file_send_success
                                                    } else {
                                                        R.string.chat_voice_file_send_failed
                                                    },
                                                ),
                                            )
                                            onDismiss()
                                        },
                                    ) {
                                        Text(stringResource(R.string.dialog_confirm))
                                    }
                                },
                            )
                        }
                    }
                }
            }
        importLauncher.launch(
            arrayOf("*/*"),
        )
    }
}
