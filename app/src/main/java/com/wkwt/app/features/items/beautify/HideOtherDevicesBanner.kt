package com.wkwt.app.features.items.beautify

import android.view.View
import com.wkwt.app.R
import com.wkwt.app.dex.dsl.dexMethod
import com.wkwt.app.features.core.FeatureCategoryIds
import com.wkwt.app.features.core.SwitchFeature

object HideOtherDevicesBanner : SwitchFeature() {
    override val technicalId = "隐藏其他设备横幅"
    override val nameRes = R.string.feature_hide_other_devices_banner_name
    override val categoryIds = listOf(FeatureCategoryIds.BEAUTIFY)
    override val descriptionRes = R.string.feature_hide_other_devices_banner_description

    private val methodSetOtherOnlineBannerVisibility by dexMethod {
        searchPackages("com.tencent.mm.ui.conversation.banner")
        returnType = "void"
        paramTypes("int")
        usingEqStrings(
            "com/tencent/mm/ui/conversation/banner/OtherOnlineBanner",
            "setVisibility",
        )
    }

    override fun onEnable() {
        methodSetOtherOnlineBannerVisibility.hookBefore {
            if (args.isNotEmpty() && args[0] is Int) {
                args[0] = View.GONE
            }
        }
    }
}
