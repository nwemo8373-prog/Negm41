<p align="center">
  <img src="website/assets/images/negm-logo.jpg" alt="نجم بيئة معزولة Logo" width="120" style="border-radius: 24px;" />
</p>

# نجم بيئة معزولة — NEGM (MORPH X Platform)

**بيئتك الثانية المعزولة داخل هاتفك • YOUR SECOND ANDROID. INSIDE YOUR PHONE.**

نجم بيئة معزولة هو تطبيق أندرويد أصلي (Kotlin + Jetpack Compose + Material 3) يوفّر مساحة عمل معزولة لتخزين الملفات، وإدارة ملفات تجربة الأجهزة الافتراضية، والنسخ الاحتياطي المشفر، وجسر إشعارات مستمر على مدار 24 ساعة، ونظام تحديثات تلقائي مرتبط مباشرةً بـ **GitHub Releases**.

---

## 1. Screenshots

> راجع [`docs/SCREENSHOTS.md`](docs/SCREENSHOTS.md) لمعرفة طريقة التقاط وإضافة لقطات الشاشة الحقيقية من التطبيق بعد البناء.

<p align="center">
  <img src="website/assets/images/negm-hero.jpg" alt="NEGM Hero Banner" width="720" />
</p>

---

## 2. Main Features

- **معالج إنشاء البيئات والأجهزة الافتراضية**:
  - 6 ملفات تجربة أجهزة: Samsung Galaxy S20 Ultra، S24 Ultra، S25 Ultra، Google Pixel 8 Pro، Pixel 9 Pro، Generic Android Device.
  - تخصيص اسم البيئة، اسم العرض، الدقة، كثافة البكسل DPI، اللغة، المنطقة، المنطقة الزمنية، الثيم، وحصة التخزين.
  - عرض مواصفات الهاتف الحقيقي (`Host Device`) بشكل منفصل تماماً وبشفافية كاملة.
- **جسر الإشعارات المستمر 24/7 (`NegmNotificationBridgeService` + `NegmEnvironmentKeepAliveService`)**:
  - يستقبل إشعارات التطبيقات المختارة (مثل WhatsApp، WhatsApp Business، Telegram، Signal، أو أي حزمة يضيفها المستخدم) عبر `NotificationListenerService`.
  - يرحّلها لحظياً داخل إشعار خاص باسم **نجم** والبيئة النشطة، مع خدمة Foreground (`dataSync`) و`WorkManager` Watchdog كل 15 دقيقة و`BootCompletedReceiver`.
- **الوصول الآمن للملفات الداخلية وإنشاء مجلد مستقل (SAF)**:
  - وصول آمن للملفات عبر **Storage Access Framework (`OpenDocumentTree`)** دون طلب صلاحيات تخزين شاملة.
  - إنشاء مجلد مستقل تماماً (`NEGM_Isolated_<env>`) داخل المسار الذي يختاره المستخدم + صندوق تخزين داخلي معزول (`documents/`, `media/`, `downloads/`, `app_data/`).
- **نظام التحديث التلقائي عبر GitHub Releases**:
  - فحص `https://api.github.com/repos/{OWNER}/{REPOSITORY}/releases/latest` مقارنةً بـ `BuildConfig.VERSION_NAME`.
  - إظهار تنبيه **"تحديث الآن"** داخل النسخة القديمة وإشعار فوري عند توفر إصدار جديد على GitHub مع رابط تنزيل الـ APK مباشرةً.
- **مركز النسخ الاحتياطي والاستعادة**:
  - أرشفة ZIP كاملة لملفات البيئة مع التحقق عبر **SHA-256** وتوقيع **Android Keystore HMAC-SHA256** وحماية ضد ثغرات Zip Slip.
- **العمل الكامل بدون إنترنت (Offline Mode)**:
  - إدارة البيئات، الملفات المعزولة، النسخ الاحتياطي، التوثيق، وفحص الحزم المحلية تعمل جميعها 100% أوفلاين.

---

## 3. Architecture

تم تنظيم المشروع بهيكلة MVVM + Repository مع فصل واضح للمسؤوليات:

- `app/src/main/java/com/example/core/` — النماذج، الأمان (`KeystoreCryptoManager`)، مراقبة الشبكة، ومعلومات الهاتف المضيف.
- `app/src/main/java/com/example/data/` — قاعدة بيانات Room (مع KSP) وDataStore Preferences.
- `app/src/main/java/com/example/virtualization/` — `VirtualEnvironmentManager`، `VirtualAppManager`، وواجهة `VirtualizationEngineAdapter` (`CompatibilityWorkspaceEngineAdapter` + `NativeVirtualizationHook`).
- `app/src/main/java/com/example/storage/` — `VirtualStorageManager` (عزل التخزين، SAF، ZIP Backup/Restore).
- `app/src/main/java/com/example/marketplace/` — كتالوج التطبيقات وفحص الحزم عبر `PackageManager` وSHA-256.
- `app/src/main/java/com/example/notifications/` — خدمة جسر الإشعارات 24/7، خدمة Foreground، و`WorkManager` Watchdog.
- `app/src/main/java/com/example/updater/` — عميل GitHub Releases API ومقارن الإصدارات الدلالية.
- `app/src/main/java/com/example/ui/` — واجهات Jetpack Compose + Material 3 بتصميم Obsidian Black / Dark Graphite / Crimson Red.
- `website/` — موقع ثابت متجاوب جاهز للنشر على GitHub Pages.
- `docs/` — التوثيق الكامل للتثبيت والبناء والمحرك واستكشاف الأخطاء.
- `.github/workflows/` — مسارات CI/CD لبناء APK ونشر GitHub Pages.

> **ملاحظة حول هيكلة Gradle:** تم إبقاء ملفات Gradle (`app/`، `build.gradle.kts`، `settings.gradle.kts`) في جذر المستودع لتعمل مباشرةً مع Android Studio وGitHub Actions وبيئات البناء دون مسارات إضافية.

---

## 4. Requirements

- Android 7.0 (API 24) أو أحدث (يوصى بـ Android 12+ للاستفادة الكاملة من ميزات النظام).
- Android Studio Ladybug / Meerkat أو أحدث مع **JDK 17**.
- لا يتطلب صلاحيات **Root** نهائياً.

---

## 5. Installation

راجع الدليل الكامل في [`docs/INSTALLATION.md`](docs/INSTALLATION.md).

---

## 6. Building from Source

```bash
# تشغيل اختبارات الوحدة و Robolectric
./gradlew testDebugUnitTest

# فحص Android Lint
./gradlew lintDebug

# بناء حزمة Debug APK
./gradlew assembleDebug
```

التفاصيل الكاملة في [`docs/BUILDING.md`](docs/BUILDING.md).

---

## 7. GitHub Actions Instructions

1. ادفع المشروع إلى مستودع GitHub على فرع `main`.
2. سيقوم مسار `.github/workflows/android-build.yml` تلقائياً بتشغيل الاختبارات والـ Lint وبناء `negm-isolated-env-debug-apk`.
3. لبناء `Release APK` موقع، أضف الأسرار التالية في `Settings -> Secrets and variables -> Actions`:
   - `KEYSTORE_BASE64`: محتوى ملف `.jks` مشفراً بصيغة Base64.
   - `STORE_PASSWORD`: كلمة مرور Keystore.
   - `KEY_PASSWORD`: كلمة مرور المفتاح (`upload`).

---

## 8. GitHub Pages Deployment

1. من إعدادات المستودع على GitHub افتح **Settings -> Pages**.
2. اختر **Source: GitHub Actions**.
3. عند أي تحديث في مجلد `website/` على فرع `main`، يقوم `.github/workflows/pages-deploy.yml` بنشر الموقع تلقائياً.

---

## 9. Release Instructions

لإصدار نسخة جديدة تصل تلقائياً إلى المستخدمين داخل التطبيق (تنبيه **تحديث الآن**) وعلى صفحة التنزيل بالموقع:

```bash
git tag v1.1.0
git push origin v1.1.0
```

سيقوم `android-build.yml` بإنشاء GitHub Release تلقائياً وإرفاق ملف الـ APK به.

---

## 10. Download Section

صفحة الإصدارات الرسمية:
**https://github.com/OWNER/REPOSITORY/releases/latest**

*(استبدل `OWNER` و `REPOSITORY` باسم حسابك واسم المستودع بعد رفعه إلى GitHub — كما يمكنك ضبطهما مباشرةً من داخل شاشة الإعدادات في التطبيق.)*

---

## 11. Known Limitations

- يعمل التطبيق حالياً في **وضع التوافق المعزول (Compatibility Workspace Mode)** ولا يدعي تشغيل نظام أندرويد ثانٍ كامل بنواة مستقلة بدون دمج محرك افتراضي أصلي متوافق (راجع [`docs/VIRTUALIZATION.md`](docs/VIRTUALIZATION.md)).
- لا يوفر التطبيق نسخة مزيفة من متجر Google Play؛ في وضع التوافق تُفتح المتاجر الرسمية عبر روابطها المعتمدة.
- التثبيت التلقائي الخفي غير مفعل التزاماً بسياسات أمان أندرويد.

---

## 12. Security & Privacy

- لا يطلب التطبيق صلاحية Root أو صلاحيات تخزين شاملة خطرة (`MANAGE_EXTERNAL_STORAGE` / `READ_MEDIA_*`).
- حماية كاملة ضد ثغرات Zip Slip عند استعادة النسخ الاحتياطية.
- توقيع وسلامة النسخ الاحتياطية عبر **Android Keystore** و **SHA-256**.
- جميع بياناتك وإشعاراتك المرحّلة تبقى محلياً على جهازك فقط.

---

## 13. Roadmap

- [ ] دعم ربط محرك افتراضي أصلي متوافق عبر `VirtualizationEngineAdapter`.
- [ ] لقطات شاشة آلية في CI وتضمينها في `website/assets/screenshots/`.
- [ ] دعم تشفير النسخ الاحتياطية بكلمة مرور إضافية اختيارية من المستخدم.

---

## 14. License

مرخص تحت رخصة **MIT** — راجع ملف [`LICENSE`](LICENSE).
