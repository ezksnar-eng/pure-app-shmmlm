package com.jeron.app;

import java.util.LinkedHashSet;
import java.util.Set;

/** يمنع تكرار إشعار نفس المكالمة لو وصلت مرتين (مرة فورية عبر الدفع، ومرة بالفحص الدوري الاحتياطي). */
final class CallNotifyTracker {
    private static final Set<String> seen = new LinkedHashSet<>();

    private CallNotifyTracker() {}

    static synchronized boolean markSeen(String callId) {
        if (seen.contains(callId)) return false;
        seen.add(callId);
        if (seen.size() > 50) seen.remove(seen.iterator().next());
        return true;
    }
}
