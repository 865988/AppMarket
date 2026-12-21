-dontwarn org.slf4j.helpers.SubstituteLogger

# Root IPC entry point launched via app_process under su
-keep class top.app.market.data.install.backend.root.RootBridgeMain {
    public static void main(java.lang.String[]);
}

# Android manifest components
-keep class top.app.market.install.InstallResultReceiver { *; }
-keep class top.app.market.install.InstallForegroundService { *; }
-keep class top.app.market.install.InstallNotificationActionReceiver { *; }

# HyperOS Focus Notification SDK (focus-api-1.4.aar ships no proguard.txt and uses kotlinx.serialization)
-keepattributes *Annotation*, InnerClasses
-keep,includedescriptorclasses class com.xzakota.hyper.notification.**$$serializer { *; }
-keepclassmembers class com.xzakota.hyper.notification.** {
    *** Companion;
}
-keepclassmembers class com.xzakota.hyper.notification.**$Companion {
    kotlinx.serialization.KSerializer serializer(...);
}

# Shizuku AIDL Binder interfaces (dev.rikka.shizuku:aidl ships an empty proguard.txt)
-keep class moe.shizuku.server.** extends android.os.IInterface { *; }
-keep class moe.shizuku.server.**$Stub { *; }
-keep class moe.shizuku.server.**$Stub$Proxy { *; }

# Strip verbose/debug Android log calls in Release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}
