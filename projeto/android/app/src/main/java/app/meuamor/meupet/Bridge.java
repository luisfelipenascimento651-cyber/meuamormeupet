package app.meuamor.meupet;

import android.Manifest;
import android.app.NotificationManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.Settings;
import android.webkit.JavascriptInterface;

/** O que o HTML pode pedir ao Android (window.AndroidApp). */
public class Bridge {
  final MainActivity a;
  Bridge(MainActivity a) { this.a = a; }

  @JavascriptInterface public String version() { return "1"; }

  @JavascriptInterface public String notifStatus() {
    NotificationManager nm = a.getSystemService(NotificationManager.class);
    if (Build.VERSION.SDK_INT >= 33 && a.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return "default";
    return nm.areNotificationsEnabled() ? "granted" : "denied";
  }

  @JavascriptInterface public void askNotif() {
    a.runOnUiThread(() -> {
      if (Build.VERSION.SDK_INT >= 33 && a.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
          && a.getSharedPreferences("mp", 0).getInt("askedNotif", 0) < 2) {
        a.getSharedPreferences("mp", 0).edit().putInt("askedNotif", a.getSharedPreferences("mp", 0).getInt("askedNotif", 0) + 1).apply();
        a.requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, MainActivity.REQ_NOTIF);
      } else if (!"granted".equals(notifStatus())) {
        Intent i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, a.getPackageName());
        a.startActivity(i);
      } else {
        Notifier.show(a, "teste", "Notificações ligadas", "É assim que os avisos dos bichinhos vão chegar.");
      }
    });
  }

  @JavascriptInterface public void notifyNow(String title, String body) { Notifier.show(a, "agora" + System.currentTimeMillis(), title, body); }

  @JavascriptInterface public void schedule(String json) { Scheduler.save(a, json); }

  @JavascriptInterface public void setGeo(String json) { Geo.save(a, json); }

  @JavascriptInterface public String locStatus() {
    if (a.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
        && a.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) return "none";
    return a.checkSelfPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED ? "bg" : "fg";
  }

  @JavascriptInterface public void askBgLocation() {
    a.runOnUiThread(() -> {
      if (!a.hasLoc()) {
        a.requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, MainActivity.REQ_BG);
      } else if (Build.VERSION.SDK_INT >= 30 && a.getSharedPreferences("mp", 0).getBoolean("askedBg", false)) {
        // No Android 11+ a opção "Permitir o tempo todo" fica na tela de permissões do app
        a.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + a.getPackageName())));
      } else if (Build.VERSION.SDK_INT >= 30) {
        a.getSharedPreferences("mp", 0).edit().putBoolean("askedBg", true).apply();
        a.requestPermissions(new String[]{Manifest.permission.ACCESS_BACKGROUND_LOCATION}, MainActivity.REQ_BG);
      } else {
        a.requestPermissions(new String[]{Manifest.permission.ACCESS_BACKGROUND_LOCATION}, MainActivity.REQ_BG);
      }
    });
  }

  @JavascriptInterface public void copy(String text) {
    a.runOnUiThread(() -> {
      ClipboardManager cm = (ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE);
      cm.setPrimaryClip(ClipData.newPlainText("Meu amor, meu pet", text));
    });
  }

  @JavascriptInterface public void vibrate(int ms) {
    Vibrator v = a.getSystemService(Vibrator.class);
    if (v != null && v.hasVibrator()) v.vibrate(VibrationEffect.createOneShot(Math.max(10, Math.min(ms, 1000)), VibrationEffect.DEFAULT_AMPLITUDE));
  }
}
