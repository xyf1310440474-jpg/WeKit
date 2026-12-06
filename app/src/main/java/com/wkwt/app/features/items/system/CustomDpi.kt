package com.wkwt.app.features.items.system

import android.util.DisplayMetrics
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import dev.ujhhgtg.reflekt.reflekt
import dev.ujhhgtg.reflekt.utils.Modifiers
import dev.ujhhgtg.reflekt.utils.toClass
import com.wkwt.app.R
import com.wkwt.app.data.KvStore.prefOption
import com.wkwt.app.dex.dsl.dexMethod
import com.wkwt.app.features.core.ClickableFeature
import com.wkwt.app.features.core.FeatureCategoryIds
import com.wkwt.app.i18n.localizedString
import com.wkwt.app.ui.content.AlertDialogContent
import com.wkwt.app.ui.content.TextButton
import com.wkwt.app.ui.utils.showComposeDialog
import com.wkwt.app.utils.android.showToast
import com.wkwt.app.utils.reflection.bool
import com.wkwt.app.utils.reflection.float
import com.wkwt.app.utils.reflection.int

object CustomDpi : ClickableFeature() {
    override val technicalId = "DPI 修改"
    override val nameRes = R.string.feature_custom_dpi_name
    override val categoryIds =
        listOf(FeatureCategoryIds.BEAUTIFY, FeatureCategoryIds.SYSTEM_PRIVACY)
    override val descriptionRes = R.string.feature_custom_dpi_description

    private val methodGetDisplayMetrics by dexMethod {
        declaredClass {
            usingString("MicroMsg.MMDensityManager")
            usingString("screenResolution_target_field")
        }
        modifiers = java.lang.reflect.Modifier.PUBLIC
        returnType = "android.util.DisplayMetrics"
        paramCount = 0
        invokeMethod {
            returnType = "boolean"
        }
    }

    private var customDpi by prefOption("custom_dpi", 360)

    override fun onEnable() {
        methodGetDisplayMetrics.hookAfter {
            val metrics = result as? DisplayMetrics ?: return@hookAfter
            applyCustomDpi(metrics)
        }

        hookTabIconScale()
    }

    override fun onClick(context: ComponentActivity) {
        showComposeDialog(context) {
            var value by remember { mutableStateOf(customDpi.toString()) }

            AlertDialogContent(
                title = { Text(stringResource(R.string.feature_custom_dpi_name)) },
                text = {
                    TextField(
                        value = value,
                        onValueChange = { value = it.filter { ch -> ch.isDigit() } },
                        label = { Text(stringResource(R.string.system_custom_dpi_width)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
                dismissButton = {
                    TextButton(onDismiss) { Text(stringResource(R.string.dialog_cancel)) }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val dpiInput = value.toIntOrNull()
                            if (dpiInput == null || dpiInput <= 0) {
                                showToast(localizedString(R.string.system_invalid_number))
                                return@TextButton
                            }
                            customDpi = dpiInput
                            onDismiss()
                        },
                    ) {
                        Text(stringResource(R.string.dialog_confirm))
                    }
                },
            )
        }
    }

    @Suppress("DEPRECATION")
    private fun applyCustomDpi(metrics: DisplayMetrics) {
        val dpi = customDpi
        val fontScale = metrics.scaledDensity / metrics.density
        metrics.density = dpi / 160.0f
        metrics.densityDpi = dpi
        metrics.scaledDensity = dpi / 160.0f * fontScale
    }

    private fun hookTabIconScale() {
        val tabIconView = "com.tencent.mm.ui.TabIconView".toClass()
        val method =
            tabIconView.reflekt().firstMethod {
                parameters(int, int, int, bool)
            }

        method.hookBefore {
            val view = thisObject ?: return@hookBefore
            val field =
                view.reflekt().firstField {
                    type = float
                    modifiers { !it.contains(Modifiers.STATIC) }
                }

            field.set(customDpi * 1.1666666f / 400.0f)
        }
    }
}
