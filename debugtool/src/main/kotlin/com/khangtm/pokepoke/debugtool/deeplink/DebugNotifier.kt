package com.khangtm.pokepoke.debugtool.deeplink

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import com.khangtm.pokepoke.core.deeplink.DeepLinkIntentFactory
import com.khangtm.pokepoke.debugtool.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** Posts a notification whose tap opens a deep link, to test links coming from a push. */
internal class DebugNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
    private val intents: DeepLinkIntentFactory,
) {

    fun canNotify(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    /** Returns false when the permission is missing. */
    fun send(uri: String): Boolean {
        if (!canNotify()) return false
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, context.getString(R.string.debugtool_notification_channel), NotificationManager.IMPORTANCE_DEFAULT),
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_bug_report)
            .setContentTitle(context.getString(R.string.debugtool_notification_title))
            .setContentText(uri)
            .setContentIntent(intents.pendingIntent(uri, requestCode = uri.hashCode()))
            .setAutoCancel(true)
            .build()
        manager.notify(uri.hashCode(), notification)
        return true
    }

    companion object {
        const val CHANNEL_ID = "debugtool"
    }
}
