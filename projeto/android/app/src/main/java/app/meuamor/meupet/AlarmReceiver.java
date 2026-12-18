package app.meuamor.meupet;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class AlarmReceiver extends BroadcastReceiver {
  @Override public void onReceive(Context c, Intent i) {
    String id = i.getStringExtra("id");
    if (id == null) return;
    Notifier.show(c, id, i.getStringExtra("title"), i.getStringExtra("body"));
  }
}
