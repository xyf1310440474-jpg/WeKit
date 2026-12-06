package com.wkwt.app.activity.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.wkwt.app.data.KvStore
import com.wkwt.app.features.core.BaseFeature
import com.wkwt.app.features.core.ClickableFeature
import com.wkwt.app.features.core.FeaturesProvider
import com.wkwt.app.features.core.NewFeatures
import com.wkwt.app.features.core.SwitchFeature
import com.wkwt.app.features.core.WkwtWhitelist

object FeatureCategoryState {
    var revision by mutableIntStateOf(0)
        private set

    val newItems: List<BaseFeature> by lazy {
        val visibleCategories = FEATURE_CATEGORIES.mapTo(mutableSetOf()) { it.id }
        WkwtWhitelist.filterAll().associateBy { it.technicalId }
            .values
            .mapNotNull { item ->
                FeaturesProvider.SOURCE_KEY_BY_FEATURE[item]?.let(
                        NewFeatures.ADDED_AT_BY_SOURCE_KEY::get,
                    )
                    ?.let { addedAt -> item to addedAt }
            }
            .filter { (item, _) -> item.categoryIds.any { it in visibleCategories } }
            .sortedWith(
                compareByDescending<Pair<BaseFeature, Long>> { it.second }
                    .thenBy { it.first.technicalId },
            )
            .map { (item, _) -> item }
    }

    fun enabledItems(): List<SwitchFeature> =
        WkwtWhitelist.filterAll().associateBy { it.technicalId }
            .values
            .filterIsInstance<SwitchFeature>()
            .filter { feature ->
                KvStore.getBoolOrDef(feature.technicalId, feature.defaultEnabled) ||
                    feature is ClickableFeature && feature.alwaysEnabled
            }
            .sortedBy { it.technicalId }

    fun notifyToggleChanged() {
        revision++
    }
}
