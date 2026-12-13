package com.simplechat.app.navigation

data class ChatTarget(
    val conversationId: String,
    val title: String,
    val isGroup: Boolean,
)

object ChatIntentExtras {
    const val CONVERSATION_ID = "extra_conversation_id"
    const val CONVERSATION_TITLE = "extra_conversation_title"
    const val IS_GROUP = "extra_is_group"
}
