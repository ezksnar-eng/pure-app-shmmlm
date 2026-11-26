package com.jeron.app;

import androidx.annotation.NonNull;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import java.util.Map;

/** يستقبل إشعارات المكالمات والرسائل فورًا (بدون انتظار الفحص الدوري)، حتى والتطبيق مسكّر تمامًا. */
public class JerFcmService extends FirebaseMessagingService {
    @Override
    public void onNewToken(@NonNull String token) {
        TokenSync.upsert(getApplicationContext(), token);
    }

    @Override
    public void onMessageReceived(@NonNull RemoteMessage msg) {
        Map<String, String> d = msg.getData();
        if (d.isEmpty()) return;
        String type = d.get("type");
        if ("call".equals(type)) {
            String callId = d.get("call_id");
            String name = d.get("caller_name");
            if (callId != null && CallNotifyTracker.markSeen(callId)) {
                Notifier.incomingCall(getApplicationContext(), name == null ? "جيرون" : name, callId);
            }
        } else if ("message".equals(type)) {
            String title = d.get("title");
            String body = d.get("body");
            String tag = d.get("tag");
            Notifier.message(getApplicationContext(), title, body, tag, null);
        }
    }
}
