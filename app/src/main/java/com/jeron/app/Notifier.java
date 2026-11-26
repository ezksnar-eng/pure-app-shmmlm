package com.jeron.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.app.RemoteInput;

final class Notifier {
    static final String CH_MSG = "jeron_messages";
    static final String CH_CALL = "jeron_calls";
    static final String CH_SVC = "jeron_service";
    static final String GROUP = "jeron_group";
    static final int SUMMARY_ID = 1001;

    private Notifier() {}

    static void channels(Context c) {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            NotificationChannel m = new NotificationChannel(CH_MSG, "الرسائل", NotificationManager.IMPORTANCE_HIGH);
            m.enableVibration(true);
            m.setLockscreenVisibility(Notification.VISIBILITY_PRIVATE);
            nm.createNotificationChannel(m);
            NotificationChannel s = new NotificationChannel(CH_SVC, "التشغيل بالخلفية", NotificationManager.IMPORTANCE_MIN);
            s.setShowBadge(false);
            nm.createNotificationChannel(s);
            NotificationChannel call = new NotificationChannel(CH_CALL, "المكالمات الواردة", NotificationManager.IMPORTANCE_HIGH);
            call.enableVibration(true);
            call.setVibrationPattern(new long[]{0, 500, 500, 500, 500, 500});
            call.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            nm.createNotificationChannel(call);
        }
    }

    static PendingIntent open(Context c, String tag) {
        Intent i = new Intent(c, MainActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        if (tag != null) i.putExtra("open_tag", tag);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getActivity(c, tag == null ? 0 : tag.hashCode(), i, flags);
    }

    static PendingIntent answerIntent(Context c, String callId) {
        Intent i = new Intent(c, MainActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        i.putExtra("answer_call", callId);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getActivity(c, ("ans" + callId).hashCode(), i, flags);
    }

    static PendingIntent declineIntent(Context c, String callId) {
        Intent i = new Intent(c, CallDeclineReceiver.class);
        i.putExtra("call_id", callId);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getBroadcast(c, ("dec" + callId).hashCode(), i, flags);
    }

    static void incomingCall(Context c, String callerName, String callId) {
        try {
            if (!NotificationManagerCompat.from(c).areNotificationsEnabled()) return;
            NotificationCompat.Builder b = new NotificationCompat.Builder(c, CH_CALL)
                    .setSmallIcon(R.drawable.ic_stat)
                    .setColor(0xFFD6338A)
                    .setContentTitle("مكالمة واردة")
                    .setContentText(callerName)
                    .setCategory(NotificationCompat.CATEGORY_CALL)
                    .setPriority(NotificationCompat.PRIORITY_MAX)
                    .setAutoCancel(true)
                    .setOngoing(true)
                    .setTimeoutAfter(35000)
                    .setFullScreenIntent(answerIntent(c, callId), true)
                    .addAction(0, "رفض", declineIntent(c, callId))
                    .addAction(0, "رد", answerIntent(c, callId))
                    .setContentIntent(answerIntent(c, callId));
            NotificationManagerCompat.from(c).notify(("call" + callId).hashCode(), b.build());
        } catch (SecurityException ignored) {
        } catch (Exception ignored) {
        }
    }

    static void cancelCall(Context c, String callId) {
        try {
            NotificationManagerCompat.from(c).cancel(("call" + callId).hashCode());
        } catch (Exception ignored) {
        }
    }

    static Notification service(Context c, String text) {
        return new NotificationCompat.Builder(c, CH_SVC)
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle("جيرون")
                .setContentText(text)
                .setOngoing(true)
                .setPriority(NotificationCompat.PRIORITY_MIN)
                .setContentIntent(open(c, null))
                .build();
    }

    static final String KEY_REPLY = "jeron_quick_reply";

    static PendingIntent replyIntent(Context c, String tag) {
        Intent i = new Intent(c, QuickReplyReceiver.class);
        i.putExtra("reply_tag", tag);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getBroadcast(c, ("reply" + tag).hashCode(), i, flags);
    }

    static void message(Context c, String title, String body, String tag, String group) {
        try {
            if (!NotificationManagerCompat.from(c).areNotificationsEnabled()) return;
            if (tag == null || tag.length() == 0) tag = "msg";
            RemoteInput ri = new RemoteInput.Builder(KEY_REPLY).setLabel("اكتب ردك").build();
            NotificationCompat.Action replyAction = new NotificationCompat.Action.Builder(0, "رد", replyIntent(c, tag)).addRemoteInput(ri).build();
            NotificationCompat.Builder b = new NotificationCompat.Builder(c, CH_MSG)
                    .setSmallIcon(R.drawable.ic_stat)
                    .setColor(0xFFD6338A)
                    .setContentTitle(title == null ? "جيرون" : title)
                    .setContentText(body == null ? "" : body)
                    .setStyle(new NotificationCompat.BigTextStyle().bigText(body == null ? "" : body))
                    .setAutoCancel(true)
                    .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setDefaults(NotificationCompat.DEFAULT_ALL)
                    .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                    .setGroup(GROUP)
                    .addAction(replyAction)
                    .setContentIntent(open(c, tag));
            NotificationManagerCompat nm = NotificationManagerCompat.from(c);
            nm.notify(tag.hashCode(), b.build());
            Notification sum = new NotificationCompat.Builder(c, CH_MSG)
                    .setSmallIcon(R.drawable.ic_stat)
                    .setColor(0xFFD6338A)
                    .setContentTitle("جيرون")
                    .setContentText("رسائل جديدة")
                    .setGroup(GROUP)
                    .setGroupSummary(true)
                    .setAutoCancel(true)
                    .setContentIntent(open(c, null))
                    .build();
            nm.notify(SUMMARY_ID, sum);
        } catch (SecurityException ignored) {
        } catch (Exception ignored) {
        }
    }
}
