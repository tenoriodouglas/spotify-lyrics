# Keep line numbers for readable crash reports.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Spotify App Remote: optional Jackson mapper is not shipped (Gson is used).
-dontwarn com.fasterxml.jackson.**
# Compile-time annotations referenced by the SDK but not shipped.
-dontwarn com.spotify.base.annotations.**
-dontwarn javax.annotation.**

# App Remote finds Spotify and maps its messages by reflection. Its bundled rules predate R8 full mode and lose the
# constructors, which makes the SDK report that Spotify is not installed.
-keep class com.spotify.android.appremote.** { *; }
-keep class com.spotify.protocol.** { *; }
