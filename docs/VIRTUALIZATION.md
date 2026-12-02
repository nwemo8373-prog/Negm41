# بنية المحرك الافتراضي — Virtualization Architecture

## الوضع الحالي: Compatibility Workspace Mode
يعمل تطبيق **نجم بيئة معزولة** عبر واجهة `VirtualizationEngineAdapter` الموجودة في:
`app/src/main/java/com/example/virtualization/VirtualizationEngineAdapter.kt`

في الوضع الافتراضي (`CompatibilityWorkspaceEngineAdapter`):
- **ما يتم تنفيذه فعلياً:**
  - عزل كامل للملفات داخل `filesDir/negm_workspaces/<envId>/`.
  - إنشاء مجلد مستقل على وحدة التخزين الداخلية عبر Storage Access Framework (`NEGM_Isolated_*`).
  - ترحيل إشعارات التطبيقات المختارة (مثل واتساب) 24/7 إلى إشعارات نجم.
  - أرشفة النسخ الاحتياطية وتوقيعها عبر Android Keystore و SHA-256.
  - واجهة جهاز افتراضي مخصصة حسب ملف التجربة (Galaxy S25 Ultra, Pixel 9 Pro, إلخ).
- **ما لا يدّعيه التطبيق:**
  - لا يدعي تشغيل نواة أندرويد ثانية كاملة أو عزل عمليات النظام على مستوى Kernel بدون محرك افتراضي أصلي.

## دمج محرك افتراضي حقيقي مستقبلاً (Native Integration Path)
1. أنشئ فئة جديدة تنفذ `VirtualizationEngineAdapter`.
2. اربطها مع **Android Virtualization Framework (AVF)** على الأجهزة المدعومة (`android.software.virtualization_framework`) أو محرك Sandbox متوافق من حيث الترخيص.
3. فعّل `supportsFullOsVirtualization = true` فقط بعد اجتياز اختبارات التشغيل الفعلي على الأجهزة الحقيقية.
4. بدّل الحقن في `NegmApplication.kt` (`NegmContainer.engineAdapter`).
