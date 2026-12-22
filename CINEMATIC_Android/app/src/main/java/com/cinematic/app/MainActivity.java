package com.cinematic.app;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;

public class MainActivity extends Activity {
    private WebView webView;
    private ValueCallback<Uri[]> fileCallback;
    private static final int FILE_CHOOSER = 901;
    private static final int NATIVE_PLAYER = 902;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(0xFF09080B);
        getWindow().setNavigationBarColor(0xFF09080B);
        webView = new WebView(this);
        webView.setBackgroundColor(0xFF0B0A0D);
        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setLoadsImagesAutomatically(true);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        webView.addJavascriptInterface(new AndroidBridge(), "CinematicAndroid");
        webView.setWebViewClient(new WebViewClient() {
            @Override public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                if (url != null && url.startsWith("file:///android_asset/")) injectNativePlayerEntry();
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view, String url) {
                if (url != null && url.startsWith("file:///android_asset/")) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); } catch (Exception ignored) {}
                return true;
            }
        });
        webView.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback, FileChooserParams params) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = callback;
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("video/*");
                try { startActivityForResult(i, FILE_CHOOSER); }
                catch (Exception e) { fileCallback = null; callback.onReceiveValue(null); }
                return true;
            }
        });
        setContentView(webView);
        webView.loadUrl("file:///android_asset/cinematic.html");
    }

    private void injectNativePlayerEntry() {
        String js = "(function(){if(document.getElementById('cin-native-player-entry'))return;"+
                "window.cinAddNativeShots=function(items){try{var id=items.titleId;if(!id||typeof U==='undefined')return;var u=U[id]||(U[id]={});u.screenshots=u.screenshots||[];items.shots.forEach(function(x){u.screenshots.push({data:x.data,date:x.date+' • '+x.time});});while(u.screenshots.length>20)u.screenshots.shift();save();if(document.querySelector('#v').dataset.id===id&&typeof redo==='function')redo();}catch(e){console.log(e)}};"+
                "var b=document.createElement('button');b.id='cin-native-player-entry';"+
                "b.textContent='▶ المشغل الاحترافي';"+
                "b.style.cssText='position:fixed;z-index:99999;bottom:calc(82px + env(safe-area-inset-bottom));left:12px;border:1px solid #9d526b;border-radius:22px;padding:12px 16px;background:linear-gradient(135deg,#9d405e,#42233d);color:white;font-weight:700;box-shadow:0 8px 26px #0009;font-size:13px';"+
                "b.onclick=function(){var h=document.querySelector('main h2,main h1');var t=h?h.innerText:'CINEMATIC';var root=document.querySelector('#v');var id=root?root.dataset.id:'';window.CinematicAndroid.openPlayer(t,id)};"+
                "document.body.appendChild(b);})();";
        webView.evaluateJavascript(js, null);
    }

    private class AndroidBridge {
        @JavascriptInterface public void openPlayer(String title, String titleId) {
            runOnUiThread(() -> {
                Intent i = new Intent(MainActivity.this, PlayerActivity.class);
                i.putExtra("title", title == null ? "CINEMATIC" : title);
                i.putExtra("titleId", titleId == null ? "" : titleId);
                startActivityForResult(i, NATIVE_PLAYER);
            });
        }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == FILE_CHOOSER && fileCallback != null) {
            Uri[] result = resultCode == RESULT_OK && data != null && data.getData() != null ? new Uri[]{data.getData()} : null;
            fileCallback.onReceiveValue(result);
            fileCallback = null;
        } else if (requestCode == NATIVE_PLAYER && resultCode == RESULT_OK && data != null) {
            java.util.ArrayList<Uri> uris = data.getParcelableArrayListExtra("shotUris");
            java.util.ArrayList<String> dates = data.getStringArrayListExtra("shotDates");
            java.util.ArrayList<String> times = data.getStringArrayListExtra("shotTimes");
            String titleId = data.getStringExtra("titleId");
            if (uris != null && !uris.isEmpty()) syncNativeShots(uris, dates, times, titleId);
        }
    }


    private void syncNativeShots(ArrayList<Uri> uris, ArrayList<String> dates, ArrayList<String> times, String titleId) {
        JSONArray items = new JSONArray();
        for (int n = 0; n < uris.size(); n++) {
            try {
                InputStream in = getContentResolver().openInputStream(uris.get(n));
                Bitmap bitmap = BitmapFactory.decodeStream(in);
                if (in != null) in.close();
                if (bitmap == null) continue;
                int max = 1280;
                if (bitmap.getWidth() > max) {
                    int h = Math.round(bitmap.getHeight() * (max / (float) bitmap.getWidth()));
                    Bitmap scaled = Bitmap.createScaledBitmap(bitmap, max, h, true);
                    bitmap.recycle(); bitmap = scaled;
                }
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                bitmap.compress(Bitmap.CompressFormat.JPEG, 76, out);
                bitmap.recycle();
                JSONObject item = new JSONObject();
                item.put("data", "data:image/jpeg;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP));
                item.put("date", dates != null && n < dates.size() ? dates.get(n) : "لقطة من المشغل");
                item.put("time", times != null && n < times.size() ? times.get(n) : "");
                items.put(item);
            } catch (Exception ignored) {}
        }
        if (items.length() > 0 && webView != null && titleId != null && !titleId.isEmpty()) {
            JSONObject payload = new JSONObject();
            try { payload.put("titleId", titleId); payload.put("shots", items); } catch (Exception ignored) {}
            webView.evaluateJavascript("if(window.cinAddNativeShots)window.cinAddNativeShots(" + payload.toString() + ");", null);
        }
    }

    @Override public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack(); else super.onBackPressed();
    }
    @Override protected void onDestroy() {
        if (fileCallback != null) fileCallback.onReceiveValue(null);
        if (webView != null) { webView.loadUrl("about:blank"); webView.destroy(); }
        super.onDestroy();
    }
}
