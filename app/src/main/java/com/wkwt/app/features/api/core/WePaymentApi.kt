package com.wkwt.app.features.api.core

import com.wkwt.app.R
import com.wkwt.app.dex.dsl.dexClass
import com.wkwt.app.dex.dsl.dexConstructor
import com.wkwt.app.dex.dsl.dexMethod
import com.wkwt.app.features.api.net.WeNetSceneApi
import com.wkwt.app.features.core.ApiFeature
import com.wkwt.app.features.core.FeatureCategoryIds
import com.wkwt.app.utils.WeLogger

object WePaymentApi : ApiFeature() {
    override val technicalId = "支付服务"
    override val nameRes = R.string.feature_we_payment_api_name
    override val categoryIds = listOf(FeatureCategoryIds.API)
    override val descriptionRes = R.string.feature_we_payment_api_description

    private const val TAG = "WePaymentApi"

    private val ctorNetSceneTransferOperation by dexConstructor {
        searchPackages("com.tencent.mm.plugin.remittance.model")
        usingEqStrings("account click info , key is %s, value is %s")
        declaredClass {
            usingEqStrings("Micromsg.NetSceneTenpayRemittanceConfirm")
            usingEqStrings("/cgi-bin/mmpay-bin/transferoperation")
        }
    }
    val classReceiveLuckyMoney by dexClass {
        method {
            name = "<init>"
            usingEqStrings("MicroMsg.NetSceneReceiveLuckyMoney")
        }
    }
    val classOpenLuckyMoney by dexClass {
        method {
            name = "<init>"
            usingEqStrings("MicroMsg.NetSceneOpenLuckyMoney")
        }
    }
    val methodReceiveLuckyMoneyOnGYNetEnd by dexMethod {
        declaredClass(classReceiveLuckyMoney.data.name)
        name = "onGYNetEnd"
        paramCount = 3
    }
    val methodOpenLuckyMoneyOnGYNetEnd by dexMethod {
        declaredClass(classOpenLuckyMoney.data.name)
        name = "onGYNetEnd"
        paramCount = 3
    }

    fun confirmTransfer(
        transactionId: String,
        transferId: String,
        payerUsername: String,
        invalidTime: Int,
    ): Boolean =
        executeTransferOperation(
            "confirm",
            transactionId,
            transferId,
            payerUsername,
            invalidTime,
        )

    fun refuseTransfer(
        transactionId: String,
        transferId: String,
        payerUsername: String,
        invalidTime: Int,
    ): Boolean =
        executeTransferOperation(
            "refuse",
            transactionId,
            transferId,
            payerUsername,
            invalidTime,
        )

    private fun executeTransferOperation(
        operation: String,
        transactionId: String,
        transferId: String,
        payerUsername: String,
        invalidTime: Int,
    ): Boolean =
        try {
            val ctor = ctorNetSceneTransferOperation.constructor
            val netScene =
                when (ctor.parameterCount) {
                    10 -> {
                        ctor.newInstance(
                            transactionId,
                            transferId,
                            0,
                            operation,
                            payerUsername,
                            invalidTime,
                            "",
                            null,
                            1,
                            null,
                        )
                    }

                    12 -> {
                        ctor.newInstance(
                            transactionId,
                            transferId,
                            0,
                            operation,
                            payerUsername,
                            invalidTime,
                            "",
                            null,
                            1,
                            null,
                            0L,
                            "",
                        )
                    }

                    13 -> {
                        ctor.newInstance(
                            transactionId,
                            transferId,
                            0,
                            operation,
                            payerUsername,
                            invalidTime,
                            "",
                            null,
                            1,
                            null,
                            0L,
                            "",
                            "",
                        )
                    }

                    14 -> {
                        ctor.newInstance(
                            transactionId,
                            transferId,
                            0,
                            operation,
                            payerUsername,
                            invalidTime,
                            "",
                            null,
                            1,
                            "",
                            null,
                            0L,
                            "",
                            "",
                        )
                    }

                    else -> {
                        error("unknown NetSceneTransferOperation constructor variant")
                    }
                }
            WeNetSceneApi.sendNetScene(netScene)
            true
        } catch (e: Exception) {
            WeLogger.e(TAG, "${operation}Transfer failed", e)
            false
        }
}
