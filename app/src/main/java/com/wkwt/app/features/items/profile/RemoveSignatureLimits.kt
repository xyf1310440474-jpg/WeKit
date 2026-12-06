package com.wkwt.app.features.items.profile

import android.view.View
import android.widget.TextView
import com.tencent.mm.plugin.setting.ui.setting.EditSignatureUI
import dev.ujhhgtg.reflekt.reflekt
import dev.ujhhgtg.reflekt.utils.toClass
import com.wkwt.app.R
import com.wkwt.app.constants.PackageNames
import com.wkwt.app.dex.dsl.dexMethod
import com.wkwt.app.features.core.FeatureCategoryIds
import com.wkwt.app.features.core.SwitchFeature
import com.wkwt.app.utils.HookHandle
import com.wkwt.app.utils.hookBeforeDirectly

object RemoveSignatureLimits : SwitchFeature() {
    override val technicalId = "移除个性签名限制"
    override val nameRes = R.string.feature_remove_signature_limits_name
    override val categoryIds = listOf(FeatureCategoryIds.PROFILE)
    override val descriptionRes = R.string.feature_remove_signature_limits_description

    private lateinit var stringMatchesMethodUnhook: HookHandle

    private lateinit var setFiltersUnhook: HookHandle

    override fun onEnable() {
        EditSignatureUI::class.reflekt()
            .firstMethod { name = "initView" }
            .apply {
                hookBefore {
                    setFiltersUnhook =
                        "${PackageNames.WECHAT}.ui.widget.MMEditText"
                            .toClass()
                            .reflekt()
                            .firstMethod {
                                name = "setFilters"
                            }
                            .hookBeforeDirectly {
                                result = null
                            }
                }

                hookAfter {
                    val activity = thisObject as EditSignatureUI
                    activity.enableOptionMenu(true)
                    (activity.reflekt().firstField { type = TextView::class }.get()!! as TextView)
                        .visibility = View.GONE
                }
            }

        methodTextWatcherAfterTextChanged.hookBefore {
            result = null
        }

        methodConfirmButtonOnClickListenerOnClick.apply {
            hookBefore {
                stringMatchesMethodUnhook =
                    String::class
                        .java
                        .reflekt()
                        .firstMethod { name = "matches" }
                        .hookBeforeDirectly { result = false }
            }
            hookAfter {
                stringMatchesMethodUnhook.unhook()
                setFiltersUnhook.unhook()
            }
        }
    }

    private val methodTextWatcherAfterTextChanged by dexMethod {
        searchPackages("com.tencent.mm.plugin.setting.ui.setting")
        declaredClass {
            method {
                name = "<init>"
                paramTypes(
                    "com.tencent.mm.plugin.setting.ui.setting.EditSignatureUI",
                    "java.lang.String",
                )
            }
            interfaceSpec {
                className = "android.text.TextWatcher"
            }
        }
        name = "afterTextChanged"
    }

    private val methodConfirmButtonOnClickListenerOnClick by dexMethod {
        searchPackages("com.tencent.mm.plugin.setting.ui.setting")
        declaredClass {
            method {
                name = "<init>"
                paramTypes("com.tencent.mm.plugin.setting.ui.setting.EditSignatureUI")
            }
            interfaceSpec {
                className = "android.view.MenuItem\$OnMenuItemClickListener"
            }
        }
        name = "onMenuItemClick"
        usingEqString(".*[")
        usingEqString("].*")
    }
}
