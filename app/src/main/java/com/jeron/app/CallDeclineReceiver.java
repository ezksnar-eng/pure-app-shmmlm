package com.jeron.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** يرفض المكالمة من زر الإشعار مباشرة، بدون ما يفتح التطبيق. */
public class CallDeclineReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        final String callId = intent.getStringExtra("call_id");
        Notifier.cancelCall(context, callId);
        new Thread(new Runnable() {
            @Override
            public void run() {
                CoreService.declineCall(context.getApplicationContext(), callId);
            }
        }).start();
    }
}
