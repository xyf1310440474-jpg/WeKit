package com.wkwt.app.features.core

import com.wkwt.app.R
import com.wkwt.app.constants.Preferences
import com.wkwt.app.dex.cache.DexCacheManager
import com.wkwt.app.dex.cache.DexItemState
import com.wkwt.app.features.items.system.SafeMode
import com.wkwt.app.i18n.localizedString
import com.wkwt.app.ui.content.DexResolutionMode
import com.wkwt.app.ui.content.DexResolutionPrompt
import com.wkwt.app.utils.TargetProcesses
import com.wkwt.app.utils.WeLogger
import com.wkwt.app.utils.android.showToast
import kotlin.time.measureTime

object FeaturesLoader {
    private const val TAG = "FeaturesLoader"

    fun loadFeatures() {
        val allFeatures = FeaturesProvider.ALL_FEATURES
        allFeatures.filterIsInstance<SwitchFeature>().forEach(SwitchFeature::loadPersistedState)

        val safeMode = SafeMode.isEnabled
        val featuresToStart =
            if (safeMode) {
                allFeatures.filterIsInstance<ApiFeature>()
            } else {
                allFeatures
            }
        if (safeMode) {
            WeLogger.i(
                TAG,
                "safe mode active: loading only ${featuresToStart.size} ApiFeature(s), " +
                    "skipping ${allFeatures.size - featuresToStart.size} feature(s)",
            )
        }

        // States are loaded for every Dex feature so settings can show errors even for features
        // that SafeMode keeps from starting; only features about to start can request resolution.
        allFeatures.filter { it.hasDexDelegates }.forEach(::loadDexState)
        val needsResolution = featuresToStart.filter {
            it.dexState == DexItemState.NeedsResolution
        }

        if (needsResolution.isNotEmpty()) {
            // Starting any feature now could run it against a missing dependency; the resolution
            // dialog restarts WeChat once the caches are rebuilt, and every process starts clean.
            WeLogger.i(
                TAG,
                "${needsResolution.size} item(s) need Dex resolution; not starting any feature",
            )
            if (TargetProcesses.isInMain) {
                DexResolutionPrompt.showWhenLauncherReady(
                    needsResolution,
                    DexResolutionMode.Startup,
                )
            }
            return
        }

        val elapsed = measureTime {
            featuresToStart.forEach { feature ->
                val errors = feature.errors
                if (errors.isNotEmpty()) {
                    WeLogger.w(TAG, "skipping ${feature.technicalPath}: $errors")
                    return@forEach
                }

                feature.startup()
            }
        }
        WeLogger.i(TAG, "loading all features took $elapsed")

        if (TargetProcesses.isInMain && Preferences.showStartupToast) {
            showToast(localizedString(R.string.noncompose_features_loaded))
        }
    }

    // ---------------------------------------------------------------------------

    /**
     * Reads the persisted state of [item] and, when valid, restores its delegates from the cache. A
     * cache that cannot be restored is deleted, and the item needs resolution again.
     */
    private fun loadDexState(item: BaseFeature) {
        val path = item.technicalPath
        val state = DexCacheManager.stateOf(item)
        item.dexState = state
        when (state) {
            DexItemState.Valid -> {
                try {
                    val missingKeys = item.loadFromCache(DexCacheManager.loadItemCache(item)!!)
                    check(missingKeys.isEmpty()) { "cache lost keys while loading: $missingKeys" }
                } catch (e: Exception) {
                    WeLogger.e(TAG, "cache load failed for $path", e)
                    runCatching { DexCacheManager.deleteCache(item.technicalId) }
                    item.dexState = DexItemState.NeedsResolution
                }
            }

            DexItemState.NeedsResolution -> {
                WeLogger.w(TAG, "$path needs Dex resolution")
            }

            is DexItemState.Failed -> {
                WeLogger.w(TAG, "$path has a recorded Dex failure: ${state.message}")
            }
        }
    }
}
