# دليل البناء من المصدر — Building from Source

## المتطلبات
- **JDK 17**
- **Android SDK** (`compileSdk = 36`, `minSdk = 24`)
- **Gradle** (مضمن عبر `gradle/wrapper/gradle-wrapper.properties`)

## خطوات البناء محلياً
```bash
# 1. تشغيل اختبارات الوحدة و Robolectric
./gradlew testDebugUnitTest

# 2. تشغيل Android Lint
./gradlew lintDebug

# 3. بناء Debug APK
./gradlew assembleDebug
# الناتج في: app/build/outputs/apk/debug/app-debug.apk
```

## بناء Release APK موقع عبر GitHub Actions
أضف الأسرار التالية في `Settings -> Secrets and variables -> Actions`:
- `KEYSTORE_BASE64`
- `STORE_PASSWORD`
- `KEY_PASSWORD`

عند دفع Tag جديد (مثل `v1.0.0`):
```bash
git tag v1.0.0
git push origin v1.0.0
```
يقوم `.github/workflows/android-build.yml` ببناء ونشر ملف APK تلقائياً داخل GitHub Releases.
