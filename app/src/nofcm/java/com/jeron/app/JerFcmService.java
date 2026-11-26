package com.jeron.app;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;

import androidx.annotation.Nullable;

/** نسخة بدون Firebase: الخدمة موجودة بالاسم فقط حتى يبني المشروع، وما تسوي شي. */
public class JerFcmService extends Service {
    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
