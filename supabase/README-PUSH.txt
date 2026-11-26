تشغيل الإشعارات الفورية (Firebase Push) — خطوة بخطوة

1) سوّ مشروع مجاني على console.firebase.google.com، وأضف تطبيق أندرويد بنفس applicationId: com.jeron.app
2) حمّل ملف google-services.json وحطه بمجلد app/ (نفس مستوى app/build.gradle) قبل البناء.
3) بملف gradle.properties غيّر: withFcm=false إلى withFcm=true
4) Firebase Console > إعدادات المشروع > حسابات الخدمة > "إنشاء مفتاح خاص جديد" (يحمّل ملف JSON).
5) Supabase > Edge Functions > أنشئ function باسم notify-push والصق محتوى supabase/functions/notify-push/index.ts، وDeploy.
6) Supabase > Edge Functions > Secrets: أضف
   FCM_SERVICE_ACCOUNT = الصق محتوى ملف JSON كامل من الخطوة 4 (كتلة وحدة)
   HOOK_SECRET = اختر أي نص سري (مثلاً كلمة طويلة عشوائية)
7) شغّل آخر تحديث بـ supabase-setup.sql (يضيف جدول push_tokens).
8) Supabase > Database > Webhooks > Create a new hook:
   - الجدول: messages — الحدث: Insert — الوجهة: Edge Function notify-push — أضف ترويسة x-hook-secret بنفس قيمة HOOK_SECRET
   - كرر نفس الخطوة لجدول calls أيضًا (Insert)

ملاحظات صدق:
- الإشعار يوصل فورًا (push حقيقي)، بس يبقى الفحص الدوري القديم شغّال كاحتياطي لو تأخر الدفع لأي سبب (أوفلاين، تقييد بطارية بالجهاز...).
- جدول push_tokens فيه رمز واحد لكل حساب (آخر جهاز سجّل دخول). لو تدخل من جهازين، الإشعار الفوري يوصل لآخر جهاز بس (الفحص الدوري يبقى يشتغل على الكل).
- إشعارات المجموعات غير مدعومة بالدفع الفوري بهالنسخة (تحتاج توزيع لكل عضو)؛ تبقى تشتغل عبر الفحص الدوري القديم.
