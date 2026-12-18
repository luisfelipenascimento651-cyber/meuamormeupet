package app.meuamor.meupet;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Depois de reiniciar o celular, atualizar o app ou mudar o horário, agenda tudo de novo. */
public class BootReceiver extends BroadcastReceiver {
  @Override public void onReceive(Context c, Intent i) {
    Scheduler.apply(c);
    Geo.apply(c);
  }
}
