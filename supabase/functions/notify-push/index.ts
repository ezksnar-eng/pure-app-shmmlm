// يرسل إشعار فوري (Firebase Push) لما توصل رسالة أو مكالمة جديدة. يُستدعى من Database Webhook بـ Supabase.
// الأسرار المطلوبة (Edge Functions > Secrets):
//   FCM_SERVICE_ACCOUNT = محتوى ملف JSON الكامل (من Firebase Console > إعدادات المشروع > حسابات الخدمة > إنشاء مفتاح خاص جديد)
//   HOOK_SECRET         = أي نص سري تختاره، وتحطه نفسه بإعداد الـ Webhook (ترويسة مخصصة) بالخطوة التالية
import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

function b64url(bytes: Uint8Array) {
  let s = btoa(String.fromCharCode(...bytes));
  return s.replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
}

async function accessToken(sa: { client_email: string; private_key: string }) {
  const now = Math.floor(Date.now() / 1000);
  const header = { alg: "RS256", typ: "JWT" };
  const claim = {
    iss: sa.client_email,
    scope: "https://www.googleapis.com/auth/firebase.messaging",
    aud: "https://oauth2.googleapis.com/token",
    iat: now,
    exp: now + 3600,
  };
  const enc = (o: unknown) => b64url(new TextEncoder().encode(JSON.stringify(o)));
  const unsigned = enc(header) + "." + enc(claim);
  const pem = sa.private_key.replace(/-----[^-]+-----/g, "").replace(/\s+/g, "");
  const der = Uint8Array.from(atob(pem), (c) => c.charCodeAt(0));
  const key = await crypto.subtle.importKey("pkcs8", der, { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" }, false, ["sign"]);
  const sig = new Uint8Array(await crypto.subtle.sign("RSASSA-PKCS1-v1_5", key, new TextEncoder().encode(unsigned)));
  const jwt = unsigned + "." + b64url(sig);
  const r = await fetch("https://oauth2.googleapis.com/token", {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: "grant_type=urn:ietf:params:oauth:grant-type:jwt-bearer&assertion=" + jwt,
  });
  const j = await r.json();
  return j.access_token as string | undefined;
}

async function sendFcm(projectId: string, accessTok: string, token: string, data: Record<string, string>) {
  const r = await fetch(`https://fcm.googleapis.com/v1/projects/${projectId}/messages:send`, {
    method: "POST",
    headers: { "Content-Type": "application/json", Authorization: "Bearer " + accessTok },
    body: JSON.stringify({ message: { token, data, android: { priority: "high" } } }),
  });
  return r.ok;
}

Deno.serve(async (req) => {
  try {
    if (req.headers.get("x-hook-secret") !== Deno.env.get("HOOK_SECRET")) return new Response("forbidden", { status: 403 });
    const sa = JSON.parse(Deno.env.get("FCM_SERVICE_ACCOUNT") || "{}");
    if (!sa.client_email || !sa.private_key || !sa.project_id) return new Response("not configured", { status: 500 });

    const body = await req.json();
    const table = body.table as string;
    const row = body.record as Record<string, unknown>;
    const svc = createClient(Deno.env.get("SUPABASE_URL")!, Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!);

    let recipient: string | null = null;
    let data: Record<string, string> = {};

    if (table === "calls" && row.status === "ringing") {
      recipient = String(row.callee);
      const { data: p } = await svc.from("profiles").select("name").eq("id", row.caller).maybeSingle();
      data = { type: "call", call_id: String(row.id), caller_name: (p?.name as string) || "جيرون" };
    } else if (table === "messages" && !row.gid) {
      recipient = String(row.receiver);
      if (recipient === String(row.sender)) return new Response("ok");
      const { data: p } = await svc.from("profiles").select("name").eq("id", row.sender).maybeSingle();
      data = { type: "message", title: (p?.name as string) || "جيرون", body: "رسالة جديدة", tag: String(row.sender) };
    } else {
      return new Response("ignored");
    }

    const { data: tok } = await svc.from("push_tokens").select("token").eq("user_id", recipient).maybeSingle();
    if (!tok?.token) return new Response("no_token");

    const access = await accessToken(sa);
    if (!access) return new Response("auth_failed", { status: 500 });
    const ok = await sendFcm(sa.project_id, access, tok.token as string, data);
    return new Response(ok ? "sent" : "fcm_failed", { status: ok ? 200 : 502 });
  } catch (e) {
    return new Response(String(e), { status: 500 });
  }
});
