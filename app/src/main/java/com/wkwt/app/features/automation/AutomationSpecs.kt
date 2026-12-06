package com.wkwt.app.features.automation

import com.wkwt.app.features.items.chat.BlockMessagesAutomation
import com.wkwt.app.features.items.chat.autoreply.AutoReplyAutomation
import com.wkwt.app.features.items.contacts.FriendAutomation
import com.wkwt.app.features.items.moments.MomentsAutomation
import com.wkwt.app.features.items.notifications.CustomNotificationsAutomation
import com.wkwt.app.features.items.payment.RedPacketAutomation
import com.wkwt.app.features.items.payment.TransferAutomation

/** Every automation feature's spec, looked up by id when the settings Activity starts. */
object AutomationSpecs {
    private val all: List<AutomationSpec> by lazy {
        listOf(
            RedPacketAutomation,
            TransferAutomation,
            MomentsAutomation.Like,
            MomentsAutomation.Repost,
            FriendAutomation,
            AutoReplyAutomation,
            BlockMessagesAutomation,
            CustomNotificationsAutomation,
        )
    }

    fun byId(id: String): AutomationSpec = all.first { it.id == id }
}
