package com.wkwt.app.features.api.ui

import android.app.Activity
import com.wkwt.app.R
import com.wkwt.app.features.core.ApiFeature
import com.wkwt.app.features.core.FeatureCategoryIds
import com.wkwt.app.ui.utils.LifecycleOwnerProvider
import com.wkwt.app.ui.utils.rootView
import com.wkwt.app.ui.utils.setLifecycleOwner

object WeViewTreeLifecycleProvider : ApiFeature() {
    override val technicalId = "Compose 生命周期提供方"
    override val nameRes = R.string.feature_we_view_tree_lifecycle_provider_name
    override val categoryIds = listOf(FeatureCategoryIds.API)

    override fun onEnable() {
        WeMainActivityBeautifyApi.addListener(
            this,
            object : WeMainActivityBeautifyApi.Listener {
                override fun onLauncherCreated(activity: Activity) {
                    val owner = LifecycleOwnerProvider.getOrCreate(activity)
                    activity.window.decorView.setLifecycleOwner(owner)
                    activity.rootView.setLifecycleOwner(owner)
                }
            },
        )
    }

    override fun onDisable() {
        WeMainActivityBeautifyApi.removeListener(this)
    }
}
