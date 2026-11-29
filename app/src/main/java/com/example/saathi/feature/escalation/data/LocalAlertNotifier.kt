package com.example.saathi.feature.escalation.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.saathi.R
import com.example.saathi.core.domain.Result
import com.example.saathi.feature.escalation.domain.Alert
import com.example.saathi.feature.escalation.domain.AlertNotifier
import com.example.saathi.feature.escalation.domain.AlertNotifierError

class LocalAlertNotifier(private val context: Context) : AlertNotifier {
    override suspend fun send(alert: Alert) = try {
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED ->
                Result.Error(AlertNotifierError.PermissionDenied)
            !NotificationManagerCompat.from(context).areNotificationsEnabled() ->
                Result.Error(AlertNotifierError.NotificationsDisabled)
            else -> {
                val channelId = channelId(alert.lowUrgency)
                createChannel(alert.lowUrgency)
                val builder = NotificationCompat.Builder(context, channelId)
                    .setSmallIcon(android.R.drawable.ic_dialog_info)
                    .setContentTitle(alert.title)
                    .setContentText(alert.message)
                    .setStyle(NotificationCompat.DecoratedCustomViewStyle())
                    .setPriority(if (alert.lowUrgency) NotificationCompat.PRIORITY_DEFAULT else NotificationCompat.PRIORITY_HIGH)
                    .setCategory(if (alert.lowUrgency) NotificationCompat.CATEGORY_STATUS else NotificationCompat.CATEGORY_ALARM)
                    .setAutoCancel(true)
                alert.contactPhone?.let { phone ->
                    builder.addAction(
                        0,
                        context.getString(R.string.escalation_call_contact, alert.contactName.orEmpty()),
                        dialIntent(phone, stableId(alert.id) xor CONTACT_REQUEST_CODE)
                    )
                }
                if (alert.emergencyGuidance) {
                    builder.addAction(
                        0,
                        context.getString(R.string.escalation_call_112),
                        dialIntent("112", stableId(alert.id) xor EMERGENCY_REQUEST_CODE)
                    )
                }
                builder.setCustomBigContentView(actionView(alert))
                NotificationManagerCompat.from(context).notify(alert.id, stableId(alert.id), builder.build())
                Result.Success(Unit)
            }
        }
    } catch (exception: SecurityException) {
        Result.Error(AlertNotifierError.PermissionDenied)
    } catch (exception: Exception) {
        Result.Error(AlertNotifierError.Unknown)
    }

    private fun createChannel(lowUrgency: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId(lowUrgency),
                context.getString(if (lowUrgency) R.string.escalation_check_in_channel_name else R.string.escalation_channel_name),
                if (lowUrgency) NotificationManager.IMPORTANCE_LOW else NotificationManager.IMPORTANCE_HIGH
            )
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun dialIntent(phone: String, requestCode: Int): PendingIntent {
        val intent = Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", phone, null))
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getActivity(context, requestCode, intent, flags)
    }

    private fun dismissIntent(alertTag: String, notificationId: Int, actionCode: Int): PendingIntent {
        val intent = Intent(context, NotificationActionReceiver::class.java)
            .putExtra(NotificationActionReceiver.EXTRA_TAG, alertTag)
            .putExtra(NotificationActionReceiver.EXTRA_NOTIFICATION_ID, notificationId)
        val requestCode = stableId(alertTag) xor actionCode
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun actionView(alert: Alert): RemoteViews = RemoteViews(
        context.packageName,
        R.layout.notification_escalation_actions
    ).apply {
        setTextViewText(R.id.escalation_notification_title, alert.title)
        setTextViewText(R.id.escalation_notification_message, alert.message)
        setContentDescription(R.id.escalation_action_sleeping, context.getString(R.string.escalation_action_sleeping))
        setContentDescription(R.id.escalation_action_busy, context.getString(R.string.escalation_action_busy))
        setContentDescription(R.id.escalation_action_handled, context.getString(R.string.escalation_action_handled))
        setOnClickPendingIntent(R.id.escalation_action_sleeping, dismissIntent(alert.id, stableId(alert.id), 3))
        setOnClickPendingIntent(R.id.escalation_action_busy, dismissIntent(alert.id, stableId(alert.id), 4))
        setOnClickPendingIntent(R.id.escalation_action_handled, dismissIntent(alert.id, stableId(alert.id), 5))
    }

    private fun stableId(alertId: String): Int = alertId.hashCode().let { if (it == 0) 1 else it }

    private fun channelId(lowUrgency: Boolean) = if (lowUrgency) CHECK_IN_CHANNEL_ID else ALERT_CHANNEL_ID

    private companion object {
        const val ALERT_CHANNEL_ID = "saathi_family_alerts"
        const val CHECK_IN_CHANNEL_ID = "saathi_check_ins"
        const val CONTACT_REQUEST_CODE = 1
        const val EMERGENCY_REQUEST_CODE = 2
    }
}

class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val tag = intent.getStringExtra(EXTRA_TAG) ?: return
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 0)
        NotificationManagerCompat.from(context).cancel(tag, notificationId)
    }

    companion object {
        const val EXTRA_TAG = "alert_tag"
        const val EXTRA_NOTIFICATION_ID = "notification_id"
    }
}
