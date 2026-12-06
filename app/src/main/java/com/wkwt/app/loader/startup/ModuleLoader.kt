package com.wkwt.app.loader.startup

import android.content.Context
import dev.ujhhgtg.reflekt.reflekt
import dev.ujhhgtg.reflekt.utils.ReflectionClassLoader
import com.wkwt.app.R
import com.wkwt.app.constants.PackageNames
import com.wkwt.app.dex.cache.DexCacheManager
import com.wkwt.app.features.core.FeaturesLoader
import com.wkwt.app.i18n.LocaleController
import com.wkwt.app.loader.api.PayloadEnvironment
import com.wkwt.app.loader.utils.ActivityProxy
import com.wkwt.app.loader.utils.HybridClassLoader
import com.wkwt.app.loader.utils.NativeLoader
import com.wkwt.app.loader.utils.OplusFontCompat
import com.wkwt.app.loader.utils.ResourcesInjector
import com.wkwt.app.utils.HostInfo
import com.wkwt.app.utils.RuntimeConfig
import com.wkwt.app.utils.TargetProcesses
import com.wkwt.app.utils.WeLogger
import com.wkwt.app.utils.reflection.ClassLoaders

/** Runs business startup against the already-created real host Application. */
object ModuleLoader {
    private const val TAG = "ModuleLoader"
    private var started = false

    fun startPayload(environment: PayloadEnvironment) {
        // PayloadEntryImpl is created reflectively by the bootstrap. Keep an explicit D8 edge so
        // debug payload builds do not discard the entry class before the reflective load.
        check(PayloadEntryImpl::class.java.name.isNotEmpty()) {
            "payload entry class is unavailable"
        }
        check(!started) { "business payload has already started in this process" }
        // Publish the actual hook bridge before any business hook helper is used.
        StartupInfo.payloadEnvironment = environment
        StartupInfo.hookBridge = environment.hookBridge
        StartupInfo.loaderService = environment.loaderService
        StartupInfo.modulePath = "/proc/self/fd/${environment.payloadApk.fd}"
        ReflectionClassLoader.value = environment.hostClassLoader
        val self = ClassLoaders.MODULE
        HybridClassLoader.INSTANCE.moduleParentClassLoader = self.parent!!
        HybridClassLoader.INSTANCE.moduleClassLoader = self
        HybridClassLoader.INSTANCE.hostClassLoader = environment.hostClassLoader
        self
            .reflekt()
            .firstField {
                name = "parent"
                superclass()
            }
            .set(HybridClassLoader.INSTANCE)
        check(R.string.res_inject_success ushr 24 == 0x69) {
            "payload resource package ID must be 0x69"
        }
        NativeLoader.configurePayload(
            environment.payloadApk,
            environment.payloadSha256,
            environment.nativeDirectory,
            environment.bootstrapApk,
        )
        HostInfo.init(environment.hostApplication)
        NativeLoader.init()
        launch(environment.hostApplication)
        started = true
    }

    private fun launch(context: Context) {
        WeLogger.d(
            TAG,
            "loading in process name=${TargetProcesses.currentName}, type=${TargetProcesses.currentType}",
        )

        DexCacheManager.init()

        val appContext = context.applicationContext ?: context
        ResourcesInjector.injectModuleRes(appContext.resources)
        LocaleController.initialize(HostInfo.application)

        if (TargetProcesses.isInMain) {
            ActivityProxy.init()
            OplusFontCompat.init()

            val prefs =
                context.getSharedPreferences(
                    "${PackageNames.WECHAT}_preferences",
                    Context.MODE_PRIVATE,
                )
            RuntimeConfig.mmPrefs = prefs
        }

        runCatching {
            FeaturesLoader.loadFeatures()
        }
            .onFailure { WeLogger.e(TAG, "failed to load features", it) }
    }
}
