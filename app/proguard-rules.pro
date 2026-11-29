-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute S

-allowaccessmodification
-optimizationpasses 3
-keep class b.ai.MainActivity { *; }
-keep class b.ai.App { *; }
-keep class b.ai.device.shell.root.ShizukuShell { *; }
-keep class b.ai.device.sys.alarm.TaskReceiver { *; }
-keep class rikka.shizuku.ShizukuProvider { *; }
-keepclassmembers class rikka.shizuku.Shizuku {
    private static rikka.shizuku.ShizukuRemoteProcess newProcess(java.lang.String[], java.lang.String[], java.lang.String);
}
-keep class rikka.shizuku.ShizukuRemoteProcess { *; }
-keep class androidx.core.content.FileProvider { *; }
-keep class com.vapro.vae.stringfog.** { *; }
-dontwarn com.vapro.vae.stringfog.**
-obfuscationdictionary obfuscation_dict.txt
-classobfuscationdictionary obfuscation_dict.txt
-packageobfuscationdictionary obfuscation_dict.txt
-repackageclasses 'b.ai'
-keepclasseswithmembernames class * {
    native <methods>;
}
-keep class b.ai.native.script.Js$Bridge { *; }
-keepclassmembers class **$Bridge {
    public java.lang.String call(java.lang.String, java.lang.String);
}
-keep interface b.ai.native.llm.Llama$OnToken { *; }
-keepclassmembers interface b.ai.native.llm.Llama$OnToken {
    public void on(java.lang.String);
}
-keep class * implements b.ai.native.llm.Llama$OnToken { *; }
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keep class **.R$* { *; }

-keepclassmembers class * {
    synthetic <methods>;
}
-keepclassmembers class * {
    *** $default$*(...);
}
-keepclassmembers class * {
    *** $composer$*(...);
}
-keepclassmembers class * {
    *** $changed$*(...);
}
-keep class androidx.compose.runtime.internal.ComposableLambdaImpl { *; }
-keep class androidx.compose.runtime.internal.ComposableLambdaKt { *; }

-dontwarn androidx.**
-dontwarn kotlin.**
-dontwarn kotlinx.**
-dontwarn dev.rikka.shizuku.**
-dontwarn com.kyant.backdrop.**
-dontwarn org.jetbrains.annotations.**
-dontwarn javax.annotation.**

-assumenosideeffects class kotlin.coroutines.jvm.internal.BaseContinuationImpl {
    private kotlin.coroutines.jvm.internal.DebugMetadata getDebugMetadataAnnotation() return null;
}
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
    public static int e(...);
    public static int wtf(...);
}
-assumenosideeffects class java.io.PrintStream {
    public void println(...);
    public void print(...);
}
# ---------------------------------------------------------------------------
# JLaTeXMath（公式渲染）：内部用反射解析 tex 命令并装载字体，整包保留最稳
# ---------------------------------------------------------------------------
-keep class org.scilab.forge.jlatexmath.** { *; }
-keep class ru.noties.jlatexmath.** { *; }
# WebView 的 JS 桥：方法名被 JS 按字符串调用，混淆后桥就断了
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
