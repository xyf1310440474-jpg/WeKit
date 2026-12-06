package com.wkwt.app.features.items.chat

import android.widget.ImageButton
import com.tencent.mm.pluginsdk.ui.chat.ChatFooter
import com.wkwt.app.R
import com.wkwt.app.dex.dsl.dexMethod
import com.wkwt.app.features.api.ui.WeChatInputBarMenuApi
import com.wkwt.app.features.core.ApiFeature
import com.wkwt.app.features.core.FeatureCategoryIds
import com.wkwt.app.features.items.chat_input_bar_menu.InputBarMenu
import com.wkwt.app.ui.utils.findViewByChildIndexes
import com.wkwt.app.ui.utils.findViewsWhich

object ChatFooterHooks : ApiFeature() {
    override val technicalId = "聊天输入栏钩子"
    override val nameRes = R.string.feature_chat_footer_hooks_name
    override val categoryIds = listOf(FeatureCategoryIds.API)
    override val descriptionRes = R.string.feature_chat_footer_hooks_description

    private val methodInitSmileyBtn by dexMethod {
        searchPackages("com.tencent.mm.pluginsdk.ui.chat")
        usingEqStrings("initSmileyBtn")
    }

    override fun onEnable() {
        methodInitSmileyBtn.hookAfter {
            val chatFooter = thisObject as ChatFooter
            val searchedView = chatFooter.findViewByChildIndexes(0)!!
            val imgButtons =
                searchedView
                    .findViewsWhich { view ->
                        view.javaClass.simpleName == "WeImageButton"
                    }
                    .map { it as ImageButton }
                    .toList()

            if (VoicePanel.isEnabled) {
                val voiceBtn = imgButtons.first()
                voiceBtn.setOnLongClickListener { view ->
                    VoicePanel.openPanel(view)
                    true
                }
            }

            if (StickerPanel.isEnabled) {
                val emojiBtn = imgButtons[1]
                emojiBtn.setOnLongClickListener { v ->
                    StickerPanel.openPanel(v)
                    true
                }
            }

            if (InputBarMenu.isEnabled) {
                val menuBtn = imgButtons.last()
                val sendBtn = WeChatInputBarMenuApi.findSendButton(chatFooter)

                listOf(menuBtn, sendBtn).forEach {
                    it.setOnLongClickListener { view ->
                        if (InputBarMenu.isEnabled) {
                            WeChatInputBarMenuApi.showMenu(view.context, chatFooter)
                            true
                        } else {
                            false
                        }
                    }
                }
            }
        }
    }
}
