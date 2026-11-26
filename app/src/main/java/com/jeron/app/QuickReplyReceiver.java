package com.jeron.app;

import android.app.RemoteInput;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * رد سريع من الإشعار. التشفير من طرف لطرف موجود بالجافاسكربت فقط (ما نكرره بجافا)،
 * فهذا يفتح التطبيق لحظة ليرسل الرسالة مشفّرة من نفس كود التطبيق، ثم يرجع تلقائيًا للخلفية.
 */
public class QuickReplyReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        String tag = intent.getStringExtra("reply_tag");
        CharSequence text = null;
        android.os.Bundle b = RemoteInput.getResultsFromIntent(intent);
        if (b != null) text = b.getCharSequence(Notifier.KEY_REPLY);
        if (tag == null || text == null || text.length() == 0) return;
        Intent open = new Intent(context, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        open.putExtra("quick_reply_tag", tag);
        open.putExtra("quick_reply_text", text.toString());
        context.startActivity(open);
    }
}
