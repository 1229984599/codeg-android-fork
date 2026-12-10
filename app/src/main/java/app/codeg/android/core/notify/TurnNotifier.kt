package app.codeg.android.core.notify

import android.Manifest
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
import androidx.core.net.toUri
import app.codeg.android.MainActivity
import app.codeg.android.R
import app.codeg.android.core.common.AppContext

/**
 * What a running turn tells the user when they have looked away.
 *
 * A turn outlives the screen: it keeps going after the app is backgrounded, and the two
 * moments worth interrupting someone for are the two they would otherwise have to keep
 * checking — it finished, or it is blocked on them. Nothing else is ever posted.
 *
 * ## What this can and cannot promise
 *
 * The socket is held open by the session screen's own ViewModel, and only while a turn is in
 * flight. That covers a switched-away app whose process is alive, which is the ordinary case
 * for minutes. It is NOT a foreground service: a process the system reclaims stops sending,
 * and a turn that outlives the process posts nothing. A foreground service would need a
 * permanent notification for the whole duration of every turn, which is a different product
 * decision than the one this makes.
 */
object TurnNotifier {

    /** One channel for both moments: a turn's end and its being blocked are the same errand. */
    private const val CHANNEL_ID = "codeg.turn"

    /** Stable per conversation, so a second notification replaces the first rather than stacks. */
    private fun notificationId(conversationId: Int) = 0x2000 + conversationId

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notify_channel_turn),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.notify_channel_turn_description)
            },
        )
    }

    /** Whether the user has let this app post anything (on 13+, an explicit yes). */
    fun allowed(context: Context): Boolean = hasPermission(context) && NotificationManagerCompat.from(context).areNotificationsEnabled()

    /**
     * The runtime grant, checked at the call as well as through [allowed]: the platform
     * annotates `notify` with `@RequiresPermission`, and a check it cannot see through a helper
     * is a check it reports as missing.
     */
    private fun hasPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    /**
     * Say that [conversationId]'s turn [title] — `finished` or `needs you`. Tapping it opens
     * that conversation through the app's own `codeg://` link, which the shell already routes.
     */
    fun post(conversationId: Int, title: String, text: String) {
        val context = AppContext.orNull() ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return
        ensureChannel(context)
        val open = PendingIntent.getActivity(
            context,
            notificationId(conversationId),
            Intent(context, MainActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                data = "codeg://session/$conversationId".toUri()
                // The activity is singleTask: this reaches the running instance instead of
                // stacking a second one, and keeps the conversation under the tap.
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(notificationId(conversationId), notification) }
    }

    /** Drop [conversationId]'s notification — the user is looking at it now. */
    fun clear(conversationId: Int) {
        val context = AppContext.orNull() ?: return
        runCatching { NotificationManagerCompat.from(context).cancel(notificationId(conversationId)) }
    }
}
