package app.meuamor.meupet;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.location.LocationManager;
import org.json.JSONArray;
import org.json.JSONObject;

public class ProximityReceiver extends BroadcastReceiver {
  @Override public void onReceive(Context c, Intent i) {
    if (i.getData() == null || !i.hasExtra(LocationManager.KEY_PROXIMITY_ENTERING)) return;
    boolean entering = i.getBooleanExtra(LocationManager.KEY_PROXIMITY_ENTERING, false);
    String key = i.getData().getLastPathSegment();
    SharedPreferences p = c.getSharedPreferences("mp", 0);
    long now = System.currentTimeMillis();
    String gate = "last:" + key + ":" + entering;
    if (now - p.getLong(gate, 0) < 20 * 60 * 1000) return; // sem avisos repetidos se o GPS oscilar
    p.edit().putLong(gate, now).apply();
    try {
      JSONObject g = new JSONObject(p.getString("geo", "{}"));
      if ("home".equals(key)) {
        if (!entering) {
          p.edit().putBoolean("out", true).apply();
          Notifier.show(c, "fora", "Você saiu de casa", g.optString("pend", "Abre o app pra ver o que falta pros bichinhos."));
        } else if (p.getBoolean("out", false)) {
          p.edit().putBoolean("out", false).apply();
          Notifier.show(c, "volta", "Bem-vinda de volta!", "Os bichinhos estavam te esperando.");
        }
      } else if (key != null && key.startsWith("place:") && entering) {
        String id = key.substring(6);
        JSONArray pl = g.optJSONArray("places");
        if (pl != null) for (int k = 0; k < pl.length(); k++) {
          JSONObject o = pl.getJSONObject(k);
          if (id.equals(o.getString("id")) && o.optString("text").length() > 0)
            Notifier.show(c, key, "Você está em: " + o.getString("name"), "Não esquece: " + o.optString("text") + ".");
        }
      }
    } catch (Exception ignored) { }
  }
}
