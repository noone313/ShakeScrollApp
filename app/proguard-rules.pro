# قواعد R8/ProGuard لبناء release.

# ---- مكوّنات Android المستدعاة بالاسم من AndroidManifest.xml ----
# AGP يولّد قواعد keep للمكوّنات المعلنة، لكن نثبّتها صراحةً حتى لا يتأثر
# التقليص أو إعادة التسمية بخدمة إمكانية الوصول أو الخدمة الأمامية أو الكبسولة أو البلاطة.
-keep class com.velo.MainActivity
-keep class com.velo.engine.VeloAccessibilityService
-keep class com.velo.engine.VeloForegroundService
-keep class com.velo.overlay.FloatingOverlayService
-keep class com.velo.tile.VeloTileService

# ---- الإعدادات تُحفظ بأسماء الثوابت (enum.name) في DataStore ----
# بدونها قد تُعاد تسمية الثوابت فيتعذّر تحميل الإعدادات المحفوظة بعد التحديث.
-keepclassmembers enum com.velo.** { *; }

# ---- Jetpack Compose ----
# قواعد المستهلك في مكتبات Compose تتكفل بالمعظم؛ نحفظ السمات التي يقرأها وقت التشغيل.
-keepattributes Signature, InnerClasses, EnclosingMethod, *Annotation*
-keep class androidx.compose.runtime.** { *; }

# ---- AndroidX DataStore ----
-keep class androidx.datastore.** { *; }

# ---- Kotlin coroutines ----
-dontwarn kotlinx.coroutines.**
-keepclassmembers class kotlinx.coroutines.** { volatile <fields>; }
-keepclassmembers class kotlin.coroutines.SafeContinuation { volatile <fields>; }
