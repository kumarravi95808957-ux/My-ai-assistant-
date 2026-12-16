package com.myassistant.ai

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class NotificationForwarderService : NotificationListenerService() {

    private var lastHash: Int = 0

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        val pkg = sbn.packageName ?: return
        if (pkg == packageName || pkg == "android" || pkg == "com.android.systemui") return

        val extras = sbn.notification?.extras ?: return
        val title = extras.getString(Notification.EXTRA_TITLE) ?: return
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: return

        val currentHash = (pkg + title + text).hashCode()
        if (currentHash == lastHash) return
        lastHash = currentHash

        val sourceLabel = when (pkg) {
            "com.whatsapp", "com.whatsapp.w4b" -> "WhatsApp Chat"
            "com.google.android.apps.messaging", "com.android.mms" -> "SMS Message"
            "com.instagram.android" -> "Instagram"
            "com.google.android.gm" -> "Gmail"
            else -> "App Notification ($pkg)"
        }

        DesktopGmailSender.forwardToDesktopGmail(applicationContext, sourceLabel, title, text)
    }
}
