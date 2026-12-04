# إصدار نسخة موقّعة من Velo

هذا الدليل يشرح كيف تُنشئ مفتاح التوقيع مرة واحدة، وتضيف أسراره إلى GitHub، ثم تنشر إصداراً عبر سير العمل [`.github/workflows/release.yml`](.github/workflows/release.yml).

> لا تضع المفتاح أو كلمات المرور في المستودع أو في أي ملف يُرفع إلى Git. جميع القيم أدناه أمثلة يجب استبدالها.

## 1) إنشاء مفتاح التوقيع (مرة واحدة فقط)

```bash
keytool -genkeypair -v \
  -keystore velo-release.jks \
  -alias velo \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -storetype JKS
```

- اختر كلمة مرور قوية للمخزن وكلمة مرور للمفتاح (يمكن أن تكونا متطابقتين).
- احتفظ بـ `velo-release.jks` خارج المستودع.

> **مهم:** إذا فقدت هذا المفتاح فلن تستطيع إصدار تحديثات تثبيت فوق النسخ المثبّتة سابقاً. احتفظ بنسخ احتياطية آمنة.

## 2) تحويل المفتاح إلى Base64

Linux / macOS:

```bash
base64 -w 0 velo-release.jks > velo-release.jks.b64
```

Windows PowerShell:

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("velo-release.jks")) | Set-Content -NoNewline velo-release.jks.b64
```

لا ترفع `velo-release.jks` ولا `velo-release.jks.b64` — كلاهما متجاهَل في `.gitignore`.

## 3) إضافة الأسرار إلى GitHub

في المستودع: **Settings → Secrets and variables → Actions → New repository secret**، وأضف:

| السر | القيمة |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | محتوى ملف `velo-release.jks.b64` كما هو (سطر واحد) |
| `KEYSTORE_PASSWORD` | كلمة مرور المخزن |
| `KEY_ALIAS` | اسم المفتاح، مثل `velo` |
| `KEY_PASSWORD` | كلمة مرور المفتاح |

## 4) إنشاء وسم ونشر إصدار

```bash
git tag v1.0.0
git push origin v1.0.0
```

عند دفع أي وسم بصيغة `v<major>.<minor>.<patch>`:

1. يشغّل سير العمل اختبارات الوحدة.
2. يبني `assembleRelease` موقّعاً (مع R8 وتقليص الموارد).
3. يتحقق من التوقيع بـ `apksigner`.
4. يولّد ملف `Velo-<version>.apk.sha256`.
5. ينشئ GitHub Release ويحمّل الـ APK وملف التحقق، مع ملاحظات مولّدة من commits منذ الوسم السابق.

`versionName` يُشتق من الوسم (`v1.0.0` ← `1.0.0`) و`versionCode` = `major*10000 + minor*100 + patch`.

## 5) البناء المحلي (اختياري)

ضع القيم في متغيرات بيئة (لا تكتبها في ملف):

```bash
export KEYSTORE_PATH=/path/to/velo-release.jks
export KEYSTORE_PASSWORD=...
export KEY_ALIAS=velo
export KEY_PASSWORD=...
bash ./gradlew assembleRelease
```

أو أنشئ `keystore.properties` محلياً في جذر المشروع (متجاهَل في Git):

```properties
KEYSTORE_PATH=/path/to/velo-release.jks
KEYSTORE_PASSWORD=...
KEY_ALIAS=velo
KEY_PASSWORD=...
```

بدون هذه القيم يبقى بناء Debug يعمل، ويفشل `assembleRelease` برسالة توضح المتغيرات الناقصة.

## 6) النسخ الاحتياطي

- خزّن `velo-release.jks` وكلمتي المرور في مدير كلمات مرور أو خزنة مشفّرة، وليس في GitHub فقط.
- عند تغيير كلمة المرور أو المفتاح، حدّث الأسرار في GitHub ثم أعد اختبار `assembleRelease` محلياً قبل الوسم التالي.
