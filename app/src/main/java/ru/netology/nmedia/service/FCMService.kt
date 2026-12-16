package ru.netology.nmedia.service

import ru.netology.nmedia.R
import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.google.gson.Gson
import dagger.hilt.android.AndroidEntryPoint
import ru.netology.nmedia.authorization.AppAuth
import javax.inject.Inject
import kotlin.jvm.java
import kotlin.random.Random

@AndroidEntryPoint
class FCMService : FirebaseMessagingService() {
    private val action = "action"
    private val content = "content"
    private val channelId = "remote"
    private val gson = Gson()

   @Inject
   lateinit var appAuth: AppAuth

    override fun onCreate() {
        super.onCreate()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = getString(R.string.channel_remote_name)
            val descriptionText = getString(R.string.channel_remote_description)
            val importance = NotificationManager.IMPORTANCE_DEFAULT
            val channel = NotificationChannel(channelId, name, importance).apply {
                description = descriptionText
            }
            val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    override fun onNewToken(token: String) {
        appAuth.sendPushToken(token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        message.data[content]?.let { rawContent ->
            try {
                val pushMessage = gson.fromJson(rawContent, PushMessage::class.java)
                val currentUserId = appAuth.state.value?.id ?: 0L

                when (pushMessage.recipientId) {
                    null -> handlePushMessage(pushMessage)
                    currentUserId -> handlePushMessage(pushMessage)
                    0L -> appAuth.sendPushToken()
                    else -> appAuth.sendPushToken()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun handlePushMessage(message: PushMessage) {
        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(message.content)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(message.content)
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        notify(notification)
    }

    private fun notify(notification: Notification) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        ) {
            NotificationManagerCompat.from(this).notify(Random.nextInt(100_000), notification)
        }
    }
}

data class PushMessage(
    val recipientId: Long?,
    val content: String,
)