# Preserve WebView @JavascriptInterface bridge methods so R8 does not rename or strip them.
-keepattributes JavascriptInterface
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keepclassmembers class com.example.dmsonly.web.DmReelGuardJavascriptBridge {
    @android.webkit.JavascriptInterface <methods>;
}
