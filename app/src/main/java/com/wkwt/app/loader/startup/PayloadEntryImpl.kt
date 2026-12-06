package com.wkwt.app.loader.startup

import androidx.annotation.Keep
import com.wkwt.app.loader.api.PayloadEntry
import com.wkwt.app.loader.api.PayloadEnvironment

/** The signed release manifest names this entry; no installed payload APK is required. */
@Keep
class PayloadEntryImpl : PayloadEntry {
    override fun start(environment: PayloadEnvironment) {
        ModuleLoader.startPayload(environment)
    }
}
