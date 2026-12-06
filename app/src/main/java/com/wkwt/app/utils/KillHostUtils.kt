package com.wkwt.app.utils

import dev.ujhhgtg.reflekt.reflekt
import dev.ujhhgtg.reflekt.utils.toClass
import com.wkwt.app.R
import com.wkwt.app.i18n.localizedString
import com.wkwt.app.utils.android.showToast
import kotlin.system.exitProcess

fun restartHost() {
    WeLogger.i("KillHostUtils", "restarting host")
    WeLogger.flush()
    showToast(localizedString(R.string.noncompose_restarting_host))
    val instance =
        "com.tencent.mm.process.KillProcessHelperActivity".toClass().reflekt().firstField().get()!!
    instance.reflekt().firstMethod().invoke(HostInfo.application, true)
}

fun killHost() {
    WeLogger.i("KillHostUtils", "killing host")
    WeLogger.flush()
    exitProcess(0)
}
