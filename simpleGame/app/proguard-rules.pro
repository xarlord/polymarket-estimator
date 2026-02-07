# ProGuard/R8 Rules for GRAVITY WELL
#
# These rules preserve gameplay-critical code during optimization
# while enabling maximum code shrinking and obfuscation.

#---------------= Preserve Gameplay Classes =---------------

# Keep domain entities (game state must be serialized)
-keep class com.gravitywell.game.domain.entity.** {
    *;
}

# Keep use cases (MVI pattern requires reflection)
-keep class com.gravitywell.game.domain.usecase.** {
    public *;
}

# Keep ViewModels (navigation and state management)
-keepclassmembers class com.gravitywell.game.presentation.** {
    public <init>(...);
    public void *(...);
}

#---------------= Compose & UI =---------------

# Keep Compose-generated classes
-keep class androidx.compose.** { *; }
-keep class kotlin.Metadata { *; }

# Preserve @Composable functions
-keep @androidx.compose.runtime.Composable class * {
    public <init>(...);
    public void *(...);
}

# Keep inline classes used for performance
-keep @kotlinx.serialization.Serializable class * { *; }
-keep @kotlinx.serialization.InternalSerializationApi class * { *; }

#---------------= Hilt Dependency Injection =---------------

# Keep Hilt-generated classes
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }
-keep class androidx.hilt.** { *; }
-keep class * extends dagger.hilt.android.internal.managers.ViewComponentManager$FragmentContextWrapper { *; }

# Keep @Inject constructors
-keepclassmembers class * {
    @dagger.* <init>(...);
}

# Keep @Module classes
-keep @dagger.Module class * { *; }

#---------------= Room Database =---------------

# Keep Room entities (required for database)
-keep class com.gravitywell.game.data.model.** { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }
-keep class * extends androidx.room.RoomDatabase

# Keep enum classes
-keepclassmembers enum com.gravitywell.game.domain.entity.** {
    *;
}

#---------------= Serialization =---------------

# Keep kotlinx.serialization
-keepattributes Signature
-keepattributes *Annotation*
-keep class kotlinx.serialization.** { *; }
-keep class kotlinx.serialization.json.** { *; }

#---------------= Game Physics =---------------

# Keep inline classes used for performance
-keep @kotlinx.serialization.Serializable class * { *; }
-keep @JvmInline class * { *; }

# Keep TrailPoint and VisualParticle (inline classes)
-keep class com.gravitywell.game.presentation.game.canvas.TrailPoint { *; }
-keep class com.gravitywell.game.presentation.game.canvas.VisualParticle { *; }
-keep class com.gravitywell.game.presentation.game.canvas.GameSnapshot { *; }

#---------------= Canvas Rendering =---------------

# Keep DrawScope extensions
-keep class androidx.compose.ui.graphics.drawscope.** { *; }

#---------------= Accessibility =---------------

# Keep AccessibilityMode sealed hierarchy
-keep class com.gravitywell.game.presentation.theme.AccessibilityMode { *; }
-keep class com.gravitywell.game.presentation.theme.AccessibilityMode$* { *; }

#---------------= Coroutines =---------------

# Keep coroutines (required for Flow)
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembernames class kotlinx.** {
    volatile <fields>;
}

#---------------= DataStore =---------------

# Keep DataStore preferences
-keep class androidx.datastore.core.** { *; }
-keep class androidx.datastore.preferences.core.** { *; }

#---------------= Kotlinx Collections Immutable =---------------

-keep class kotlinx.collections.immutable.** { *; }
-keep interface kotlinx.collections.immutable.** { *; }

#---------------= Optimization =---------------

# Enable aggressive optimization
-optimizationpasses 5
-dontusemixedcaseclassnames
-dontskipnonpubliclibraryclasses
-dontpreverify
-verbose

#---------------= R8 Full Mode =---------------

# Enable R8 full mode (requires Android Gradle Plugin 8.0+)
-keep class * { *; }

#---------------= Logging =---------------

# Remove logging in release builds
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
    public static *** i(...);
}

# Keep Timber for debugging (if using)
-keep class timber.log.Timber { *; }
-keep class timber.log.Timber { *; }

#---------------= Native Libraries =---------------

# Keep native methods (if using JNI)
-keepclasseswithmembernames class * {
    native <methods>;
}

#---------------= Reflection =---------------

# Keep classes used in reflection
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

#---------------= Performance Monitoring =---------------

# Keep GameProfiler for debugging
-keep class com.gravitywell.game.performance.** { *; }

#---------------= Testing =---------------

# Keep test-only code (can be removed in production)
-dontwarn **/*Test

#---------------= Warnings to Ignore =---------------

# Ignore warnings about missing classes
-dontwarn java.lang.**
-dontwarn javax.lang.**
-dontwarn kotlin.**
-dontwarn kotlinx.**

#---------------= Keep Line Numbers for Stack Traces =---------------

# Keep source file name and line number for debugging
-keepattributes SourceFile,LineNumberTable

#---------------= Obfuscation =---------------

# Obfuscate but keep game state readable for debugging
-keep class com.gravitywell.game.domain.entity.GameState {
    public <fields>;
}

#---------------= Keep Annotations =---------------

# Keep all annotations (Compose, Hilt, Room require them)
-keep @* interface * { *; }
-keepattributes *Annotation*
-keepattributes Signature
-keepattributes InnerClasses
-keepattributes EnclosingMethod

#---------------= Native Libraries (if using) =---------------

-keepclasseswithmembernames class * {
    native <methods>;
}

#---------------= End of Rules =---------------

# Custom rules for GRAVITY WELL specific optimizations
# Add game-specific rules above this line
