package com.apexdrive.k2501;

import android.service.notification.NotificationListenerService;

/**
 * Exists only so the launcher can use MediaSessionManager.getActiveSessions().
 * Android only grants that call to an app with an enabled notification
 * listener, which is what lets APEX Drive control the active player on
 * K2501 firmware that ignores injected media key events.
 */
public class MediaListenerService extends NotificationListenerService {
    // No callback work needed; presence of the enabled listener is the grant.
}
