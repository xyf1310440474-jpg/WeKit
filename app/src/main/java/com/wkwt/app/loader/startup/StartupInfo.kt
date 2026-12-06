package com.wkwt.app.loader.startup

import com.wkwt.app.loader.abc.IHookBridge
import com.wkwt.app.loader.abc.ILoaderService
import com.wkwt.app.loader.api.InjectionMode
import com.wkwt.app.loader.api.PayloadEnvironment
import com.wkwt.app.loader.api.TelegramRootAccess

object StartupInfo {
    lateinit var payloadEnvironment: PayloadEnvironment
    val injectionMode: InjectionMode
        get() = payloadEnvironment.injectionMode

    val telegramRootAccess: TelegramRootAccess?
        get() = payloadEnvironment.telegramRootAccess

    lateinit var modulePath: String
    lateinit var loaderService: ILoaderService
    lateinit var hookBridge: IHookBridge
}
