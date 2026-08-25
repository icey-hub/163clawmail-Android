# Retrofit
-keepattributes Signature
-keepattributes Exceptions
-keep class com.clawemail.app.model.** { *; }
-keep class com.clawemail.app.api.** { *; }

# Moshi
-keep class com.squareup.moshi.** { *; }
-keepclassmembers class * {
    @com.squareup.moshi.Json <fields>;
}
