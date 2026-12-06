package com.wkwt.app.features.items.chat

import com.wkwt.app.R
import com.wkwt.app.dex.dsl.dexClass
import com.wkwt.app.features.core.FeatureCategoryIds
import com.wkwt.app.features.core.SwitchFeature

object DisableTypingStatusUploading : SwitchFeature() {
    override val technicalId = "禁止上传正在输入状态"
    override val nameRes = R.string.feature_disable_typing_status_uploading_name
    override val categoryIds = listOf(FeatureCategoryIds.CHAT)
    override val descriptionRes = R.string.feature_disable_typing_status_uploading_description

    private val classMmTypingSendReq by
        dexClass(allowFailure = true) {
            searchPackages("com.tencent.mm.modelsimple")
            usingEqString(
                "null cannot be cast to non-null type com.tencent.mm.protocal.MMTypingSend.Req",
            )
            usingEqString("autoAuth")
        }

    override fun onEnable() {
        if (!classMmTypingSendReq.isFound) return

        classMmTypingSendReq
            .reflekt()
            .firstMethod { name = "doScene" }
            .hookBefore {
                result = -1
            }
    }
}
