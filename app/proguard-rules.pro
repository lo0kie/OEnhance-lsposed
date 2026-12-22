-optimizationpasses 5
-allowaccessmodification

-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int println(...);
}

-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

-keep class com.highcapable.yukihookapi.** { *; }
-dontwarn com.highcapable.yukihookapi.**
-keep class io.github.libxposed.** { *; }
-keepclassmembers class * implements io.github.libxposed.api.XposedInterface$Hooker {
    public java.lang.Object intercept(io.github.libxposed.api.XposedInterface$Chain);
}
-keepclassmembers,allowobfuscation class * implements io.github.libxposed.api.XposedInterface$Hooker {
    <init>(...);
}
