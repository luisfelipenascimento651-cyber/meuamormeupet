package app.meuamor.meupet;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import org.json.JSONArray;
import org.json.JSONObject;

/** Agenda os avisos que o app calculou para as próximas horas, pra tocarem mesmo com o app fechado. */
public class Scheduler {
  static SharedPreferences prefs(Context c) { return c.getSharedPreferences("mp", 0); }

  static void save(Context c, String json) {
    prefs(c).edit().putString("sched", json).apply();
    apply(c);
  }

  static Intent intent(Context c, String id) {
    return new Intent(c, AlarmReceiver.class).setData(Uri.parse("meupet://aviso/" + Uri.encode(id)));
  }

  static synchronized void apply(Context c) {
    AlarmManager am = c.getSystemService(AlarmManager.class);
    SharedPreferences p = prefs(c);
    try {
      JSONArray old = new JSONArray(p.getString("ids", "[]"));
      for (int i = 0; i < old.length(); i++) {
        PendingIntent pi = PendingIntent.getBroadcast(c, 0, intent(c, old.getString(i)), PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
        if (pi != null) { am.cancel(pi); pi.cancel(); }
      }
      JSONArray list = new JSONArray(p.getString("sched", "[]")), ids = new JSONArray();
      long now = System.currentTimeMillis();
      boolean exact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms();
      for (int i = 0; i < list.length(); i++) {
        JSONObject o = list.getJSONObject(i);
        long at = o.getLong("at");
        if (at <= now) continue;
        String id = o.getString("id");
        Intent it = intent(c, id).putExtra("id", id).putExtra("title", o.optString("title")).putExtra("body", o.optString("body"));
        PendingIntent pi = PendingIntent.getBroadcast(c, 0, it, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        ids.put(id);
      }
      p.edit().putString("ids", ids.toString()).apply();
    } catch (Exception ignored) { }
  }
}
