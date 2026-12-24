# Still Meditation ProGuard / R8 rules
-keepattributes *Annotation*
-dontwarn androidx.datastore.**
-dontwarn kotlinx.coroutines.**

# Keep DataStore preferences & Compose ViewModel reflection constructors
-keepclassmembers class * extends androidx.lifecycle.AndroidViewModel {
    <init>(android.app.Application);
}
-keepclassmembers class com.still.meditation.model.** { *; }
