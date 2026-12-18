package app.meuamor.meupet;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.webkit.GeolocationPermissions;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

/** Tela única: o app (HTML local) dentro de uma WebView, com acesso a GPS, fotos, notificações e links externos. */
public class MainActivity extends Activity {
  static final int REQ_FILE = 1, REQ_LOC = 2, REQ_NOTIF = 3, REQ_BG = 4;
  static final String HOME = "file:///android_asset/www/index.html";
  WebView web;
  ValueCallback<Uri[]> fileCb;
  GeolocationPermissions.Callback geoCb;
  String geoOrigin;

  @Override protected void onCreate(Bundle saved) {
    super.onCreate(saved);
    Notifier.channel(this);
    web = new WebView(this);
    web.setOverScrollMode(View.OVER_SCROLL_NEVER);
    setContentView(web);
    WebSettings s = web.getSettings();
    s.setJavaScriptEnabled(true);
    s.setDomStorageEnabled(true);
    s.setDatabaseEnabled(true);
    s.setMediaPlaybackRequiresUserGesture(false);
    s.setAllowFileAccess(true);
    s.setGeolocationEnabled(true);
    s.setTextZoom(100);
    s.setSupportMultipleWindows(false);
    s.setCacheMode(WebSettings.LOAD_DEFAULT);
    web.addJavascriptInterface(new Bridge(this), "AndroidApp");
    web.setWebViewClient(new WebViewClient() {
      @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
        Uri u = r.getUrl();
        if ("file".equals(u.getScheme())) return false;
        openExternal(u);
        return true;
      }
    });
    web.setWebChromeClient(new WebChromeClient() {
      @Override public void onGeolocationPermissionsShowPrompt(String origin, GeolocationPermissions.Callback cb) {
        if (hasLoc()) { cb.invoke(origin, true, false); return; }
        geoCb = cb; geoOrigin = origin;
        requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_LOC);
      }
      @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
        if (fileCb != null) fileCb.onReceiveValue(null);
        fileCb = cb;
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("image/*");
        try { startActivityForResult(Intent.createChooser(i, "Escolher foto"), REQ_FILE); }
        catch (ActivityNotFoundException e) { fileCb = null; cb.onReceiveValue(null); return false; }
        return true;
      }
    });
    if (saved != null) web.restoreState(saved);
    if (web.getUrl() == null) web.loadUrl(HOME);
  }

  boolean hasLoc() {
    return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        || checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
  }

  void openExternal(Uri u) {
    try {
      Intent i = new Intent(Intent.ACTION_VIEW, u);
      i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      startActivity(i);
    } catch (ActivityNotFoundException e) {
      Toast.makeText(this, "Nenhum app abre esse link", Toast.LENGTH_SHORT).show();
    }
  }

  void js(String code) { runOnUiThread(() -> web.evaluateJavascript(code, null)); }

  @Override protected void onActivityResult(int req, int res, Intent data) {
    super.onActivityResult(req, res, data);
    if (req == REQ_FILE && fileCb != null) {
      Uri[] r = (res == RESULT_OK && data != null && data.getData() != null) ? new Uri[]{data.getData()} : null;
      fileCb.onReceiveValue(r);
      fileCb = null;
    }
  }

  @Override public void onRequestPermissionsResult(int req, String[] perms, int[] grants) {
    super.onRequestPermissionsResult(req, perms, grants);
    boolean ok = false;
    for (int g : grants) if (g == PackageManager.PERMISSION_GRANTED) ok = true;
    if (req == REQ_LOC && geoCb != null) { geoCb.invoke(geoOrigin, ok, false); geoCb = null; js("window.onNativeLoc&&onNativeLoc()"); }
    if (req == REQ_NOTIF) js("window.onNativeNotif&&onNativeNotif()");
    if (req == REQ_BG) js("window.onNativeLoc&&onNativeLoc()");
  }

  @SuppressWarnings("deprecation")
  @Override public void onBackPressed() {
    web.evaluateJavascript("(window.appBack?appBack():false)", v -> {
      if ("true".equals(v)) return;
      if (web.canGoBack()) web.goBack(); else moveTaskToBack(true);
    });
  }

  @Override protected void onResume() { super.onResume(); web.onResume(); js("window.onNativeLoc&&onNativeLoc()"); }
  @Override protected void onPause() { web.evaluateJavascript("window.flushAll&&flushAll()", null); web.onPause(); super.onPause(); }
  @Override protected void onSaveInstanceState(Bundle out) { super.onSaveInstanceState(out); web.saveState(out); }
}
