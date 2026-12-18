package app.meuamor.meupet;

import android.Manifest;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.LocationManager;
import android.net.Uri;
import org.json.JSONArray;
import org.json.JSONObject;

/** Cercas de localização do próprio Android: avisa ao sair de casa e ao chegar num lugar salvo, com o app fechado. */
public class Geo {
  static SharedPreferences prefs(Context c) { return c.getSharedPreferences("mp", 0); }

  static void save(Context c, String json) {
    SharedPreferences p = prefs(c);
    String sig = json.replaceAll("\"pend\":\"[^\"]*\"", "").replaceAll("\"text\":\"[^\"]*\"", "");
    boolean changed = !sig.equals(p.getString("geoSig", ""));
    p.edit().putString("geo", json).putString("geoSig", sig).apply();
    if (changed) apply(c);
  }

  static Intent intent(Context c, String key) {
    return new Intent(c, ProximityReceiver.class).setData(Uri.parse("meupet://geo/" + Uri.encode(key)));
  }

  static synchronized void apply(Context c) {
    SharedPreferences p = prefs(c);
    LocationManager lm = c.getSystemService(LocationManager.class);
    try {
      JSONArray old = new JSONArray(p.getString("geoKeys", "[]"));
      for (int i = 0; i < old.length(); i++) {
        PendingIntent pi = PendingIntent.getBroadcast(c, 0, intent(c, old.getString(i)), PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_MUTABLE);
        if (pi != null) { try { lm.removeProximityAlert(pi); } catch (SecurityException ignored) { } pi.cancel(); }
      }
      JSONArray keys = new JSONArray();
      boolean ok = c.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
          || c.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
      if (ok) {
        JSONObject g = new JSONObject(p.getString("geo", "{}"));
        JSONObject h = g.optJSONObject("home");
        if (h != null) add(c, lm, keys, "home", h.getDouble("lat"), h.getDouble("lng"), (float) h.optDouble("r", 250));
        JSONArray pl = g.optJSONArray("places");
        if (pl != null) for (int i = 0; i < pl.length(); i++) {
          JSONObject o = pl.getJSONObject(i);
          add(c, lm, keys, "place:" + o.getString("id"), o.getDouble("lat"), o.getDouble("lng"), 150f);
        }
      }
      p.edit().putString("geoKeys", keys.toString()).apply();
    } catch (Exception ignored) { }
  }

  static void add(Context c, LocationManager lm, JSONArray keys, String key, double lat, double lng, float r) {
    PendingIntent pi = PendingIntent.getBroadcast(c, 0, intent(c, key), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE);
    try { lm.addProximityAlert(lat, lng, r, -1, pi); keys.put(key); } catch (SecurityException ignored) { }
  }
}
