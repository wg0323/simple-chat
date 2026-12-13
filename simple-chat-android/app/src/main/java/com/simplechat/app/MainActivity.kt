package com.simplechat.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.simplechat.app.navigation.AppRoot
import com.simplechat.app.navigation.ChatIntentExtras
import com.simplechat.app.navigation.ChatTarget
import com.simplechat.app.ui.theme.SimpleChatTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as SimpleChatApp).container
        handleChatIntent(intent, container)
        setContent {
            SimpleChatTheme {
                AppRoot(container)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleChatIntent(intent, (application as SimpleChatApp).container)
    }

    private fun handleChatIntent(intent: Intent?, container: AppContainer) {
        val launchIntent = intent ?: return
        val conversationId = launchIntent.getStringExtra(ChatIntentExtras.CONVERSATION_ID) ?: return
        container.pendingChat.value = ChatTarget(
            conversationId = conversationId,
            title = launchIntent.getStringExtra(ChatIntentExtras.CONVERSATION_TITLE).orEmpty(),
            isGroup = launchIntent.getBooleanExtra(ChatIntentExtras.IS_GROUP, false),
        )
        launchIntent.removeExtra(ChatIntentExtras.CONVERSATION_ID)
    }
}
