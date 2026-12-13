package com.simplechat.app.notification

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import com.simplechat.app.MainActivity
import com.simplechat.app.R
import com.simplechat.app.data.ConversationTitleCache
import com.simplechat.app.data.SocketEvent
import com.simplechat.app.data.model.MessageContent
import com.simplechat.app.data.model.MessageContentParser
import com.simplechat.app.navigation.ChatIntentExtras
import kotlinx.coroutines.flow.StateFlow

/**
 * 进程存活时的本地通知：前台且停在当前会话时不打扰，其余情况提示。
 */
class MessageNotifier(
    private val context: Context,
    private val conversationCache: ConversationTitleCache,
    private val activeConversation: StateFlow<String?>,
    private val myUserIdProvider: () -> String?,
) {

    private val manager = NotificationManagerCompat.from(context)

    init {
        createChannel()
    }

    @SuppressLint("MissingPermission")
    fun notifyMessage(event: SocketEvent.MessageNew) {
        val message = event.message
        if (message.senderId != null && message.senderId == myUserIdProvider()) {
            return
        }
        if (isAppVisible() && activeConversation.value == event.conversationId) {
            return
        }
        if (!canPostNotifications()) {
            return
        }
        val cached = conversationCache.get(event.conversationId)
        val title = cached?.title?.takeIf { it.isNotBlank() }
            ?: context.getString(R.string.app_name)
        val content = MessageContentParser.parse(message.type, message.content)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(ChatIntentExtras.CONVERSATION_ID, event.conversationId)
            putExtra(ChatIntentExtras.CONVERSATION_TITLE, title)
            putExtra(ChatIntentExtras.IS_GROUP, cached?.isGroup ?: false)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            event.conversationId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(preview(content))
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()
        manager.notify(notificationId(event.conversationId), notification)
    }

    fun cancel(conversationId: String) {
        manager.cancel(notificationId(conversationId))
    }

    fun cancelAll() {
        manager.cancelAll()
    }

    private fun preview(content: MessageContent): String = when (content) {
        is MessageContent.Text -> content.text
        is MessageContent.Images -> content.text ?: context.getString(R.string.photo_message)
        is MessageContent.Voice -> context.getString(R.string.voice_message)
        is MessageContent.System -> content.text
        MessageContent.Unknown -> context.getString(R.string.message_fallback)
    }

    private fun notificationId(conversationId: String): Int = conversationId.hashCode()

    private fun isAppVisible(): Boolean =
        ProcessLifecycleOwner.get().lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)

    private fun canPostNotifications(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return true
        }
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun createChannel() {
        val systemManager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.notification_channel_desc)
        }
        systemManager.createNotificationChannel(channel)
    }

    companion object {
        private const val CHANNEL_ID = "simple_chat_messages"
    }
}
