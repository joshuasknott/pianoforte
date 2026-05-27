-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

-keep class com.example.pianoforte.music.** { *; }
-keep class com.example.pianoforte.tutor.** { *; }

-dontwarn kotlinx.serialization.**
