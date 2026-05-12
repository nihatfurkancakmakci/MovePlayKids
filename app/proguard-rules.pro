# ProGuard / R8 Rules — MovePlay Kids

# ── Hilt ──
-keepnames @dagger.hilt.android.lifecycle.HiltViewModel class * extends androidx.lifecycle.ViewModel

# ── Room ──
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keepclassmembers class * {
    @androidx.room.* <fields>;
    @androidx.room.* <methods>;
}

# ── MediaPipe ──
-keep class com.google.mediapipe.** { *; }
-keep class com.google.protobuf.** { *; }

# ── TFLite GPU ──
-keep class org.tensorflow.** { *; }

# ── Gson / JSON ──
-keepattributes Signature
-keepattributes *Annotation*
-dontwarn sun.misc.**
-keep class com.google.gson.** { *; }
-keep class com.moveplaykids.domain.model.** { *; }

# ── CameraX ──
-keep class androidx.camera.** { *; }

# ── Coroutines ──
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembernames class kotlinx.** { volatile <fields>; }

# ── Genel ──
-dontwarn kotlin.**
-keepclassmembers class ** {
    @kotlinx.coroutines.* <methods>;
}
