# Manifest entry points and the fixed JNI ABI retain their names; other reachable code is obfuscated.
-keep class quran.delivery.Probe { *; }
-keep class quran.delivery.ShellCredentialInput { *; }
-keep class quran.milli.JniBridge { *; }
-keep class quran.milli.ImportBridge { *; }
# Dictionary computes its own package name before loading DictionaryData through reflection.
-keep class org.brotli.dec.Dictionary { *; }
-keep class org.brotli.dec.DictionaryData { *; }
# The prototype's independent offset diagnostic uses these two field names; production search does not.
-keepclassmembers class com.example.quran.core.search.translation.SearchText {
    int[] starts;
    int[] ends;
}
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,AnnotationDefault,SourceFile,LineNumberTable
