# Keep line numbers for readable crash reports.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Spotify App Remote: optional Jackson mapper is not shipped (Gson is used).
-dontwarn com.fasterxml.jackson.**
# Compile-time annotations referenced by the SDK but not shipped.
-dontwarn com.spotify.base.annotations.**
-dontwarn javax.annotation.**
