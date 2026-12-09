package com.mikazuki.pocketfamiliar.service

import android.service.notification.NotificationListenerService

/**
 * Enables Android active-media-session access only after the user grants
 * Notification Access. Notification text and content are not read or stored.
 */
class MusicSessionNotificationListener : NotificationListenerService()
