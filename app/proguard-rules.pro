# Keep Media3 session service names referenced from the manifest.
-keep class com.lumi.music.playback.LumiPlaybackService { *; }
# kotlinx.serialization generated serializers
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.lumi.music.**$$serializer { *; }
-keepclassmembers class com.lumi.music.** { *** Companion; }
