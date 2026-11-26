package com.jeron.app;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.firebase.messaging.FirebaseMessaging;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** يسجّل رمز الجهاز (FCM token) بقاعدة البيانات حتى يوصل الإشعار الفوري لهذا المستخدم. */
final class TokenSync {
    private TokenSync() {}

    static void sync(final Context c) {
        try {
            FirebaseMessaging.getInstance().getToken().addOnCompleteListener(task -> {
                if (task.isSuccessful() && task.getResult() != null) upsert(c, task.getResult());
            });
        } catch (Exception ignored) {
        }
    }

    static void upsert(final Context c, final String token) {
        new Thread(() -> {
            SharedPreferences sp = Prefs.sp(c);
            String url = sp.getString("url", ""), key = sp.getString("key", ""), auth = sp.getString("token", ""), uid = sp.getString("uid", "");
            if (url.isEmpty() || auth.isEmpty() || uid.isEmpty()) return;
            HttpURLConnection conn = null;
            try {
                conn = (HttpURLConnection) new URL(url + "/rest/v1/push_tokens?on_conflict=user_id").openConnection();
                conn.setConnectTimeout(12000);
                conn.setReadTimeout(12000);
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);
                conn.setRequestProperty("apikey", key);
                conn.setRequestProperty("Authorization", "Bearer " + auth);
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setRequestProperty("Prefer", "resolution=merge-duplicates");
                String body = "{\"user_id\":\"" + uid + "\",\"token\":\"" + token.replace("\"", "") + "\"}";
                OutputStream o = conn.getOutputStream();
                o.write(body.getBytes("UTF-8"));
                o.close();
                conn.getResponseCode();
            } catch (Exception ignored) {
            } finally {
                if (conn != null) conn.disconnect();
            }
        }).start();
    }
}
