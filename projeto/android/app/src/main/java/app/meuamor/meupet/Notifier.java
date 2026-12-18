package app.meuamor.meupet;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;

public class Notifier {
  static final String CH = "cuidados";

  static void channel(Context c) {
    NotificationManager nm = c.getSystemService(NotificationManager.class);
    if (nm.getNotificationChannel(CH) != null) return;
    NotificationChannel ch = new NotificationChannel(CH, "Avisos dos bichinhos", NotificationManager.IMPORTANCE_HIGH);
    ch.setDescription("Remédio, ração, lembretes, saudade e lugares");
    ch.enableVibration(true);
    ch.setVibrationPattern(new long[]{0, 180, 120, 180});
    ch.enableLights(true);
    ch.setLightColor(Color.rgb(127, 217, 154));
    nm.createNotificationChannel(ch);
  }

  static void show(Context c, String id, String title, String body) {
    channel(c);
    Intent open = new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
    PendingIntent pi = PendingIntent.getActivity(c, 0, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    Notification n = new Notification.Builder(c, CH)
        .setSmallIcon(R.drawable.ic_stat_paw)
        .setColor(Color.rgb(63, 174, 106))
        .setContentTitle(title)
        .setContentText(body)
        .setStyle(new Notification.BigTextStyle().bigText(body))
        .setContentIntent(pi)
        .setAutoCancel(true)
        .setCategory(Notification.CATEGORY_REMINDER)
        .build();
    try { c.getSystemService(NotificationManager.class).notify(id.hashCode(), n); } catch (SecurityException ignored) { }
  }
}
