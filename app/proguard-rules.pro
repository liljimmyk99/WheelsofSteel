# kotlinx.serialization: keep generated serializers and companions of @Serializable classes.
-keepattributes *Annotation*, InnerClasses, Signature
-dontnote kotlinx.serialization.**
-keepclassmembers class **$$serializer { *; }
-keepclassmembers @kotlinx.serialization.Serializable class ** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}

# Ktor server (CIO, WebSockets) uses reflection/ServiceLoader and optional JVM-only classes.
-keep class io.ktor.** { *; }
-keepclassmembers class io.ktor.** { volatile <fields>; }
-dontwarn io.ktor.**
-dontwarn java.lang.management.**
-dontwarn org.slf4j.**
-dontwarn org.codehaus.mojo.animal_sniffer.**

# Media3 ships its own consumer rules; keep the session service entry points.
-keep class androidx.media3.session.MediaSessionService { *; }

# WebView JS bridge: methods called from the YouTube IFrame page by name.
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
