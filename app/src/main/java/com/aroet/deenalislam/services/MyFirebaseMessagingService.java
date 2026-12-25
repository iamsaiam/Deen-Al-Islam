package com.aroet.deenalislam.services;

import androidx.annotation.NonNull;
import com.aroet.deenalislam.utils.NotificationHelper;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

public class MyFirebaseMessagingService extends FirebaseMessagingService {

    @Override
    public void onMessageReceived(@NonNull RemoteMessage remoteMessage) {
        // Handle both notification and data payloads
        String title = null;
        String body = null;

        if (remoteMessage.getNotification() != null) {
            title = remoteMessage.getNotification().getTitle();
            body = remoteMessage.getNotification().getBody();
        }

        if (remoteMessage.getData().size() > 0) {
            if (title == null) title = remoteMessage.getData().get("title");
            if (body == null) body = remoteMessage.getData().get("body");
        }

        if (title != null || body != null) {
            NotificationHelper.sendFCMNotification(this, title, body);
        }
    }

    @Override
    public void onNewToken(@NonNull String token) {
        // Log or send token to server if needed - but do not log full token in production
        // com.google.firebase.messaging.FirebaseMessaging.getInstance().subscribeToTopic("updates");
    }
}
