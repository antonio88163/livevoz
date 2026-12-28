package br.livevoz;

import android.app.*;
import android.content.Intent;
import android.os.*;

/** Serviço em primeiro plano: segura o app vivo quando está minimizado. */
public class Fundo extends Service {
    private PowerManager.WakeLock trava;

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public void onCreate() {
        Notification.Builder b = new Notification.Builder(this)
                .setSmallIcon(android.R.drawable.ic_btn_speak_now)
                .setContentTitle("Antônio Live ligado")
                .setContentText("Toca pra abrir")
                .setContentIntent(PendingIntent.getActivity(this, 0,
                        new Intent(this, Main.class), PendingIntent.FLAG_IMMUTABLE));
        if (Build.VERSION.SDK_INT >= 26) {
            getSystemService(NotificationManager.class).createNotificationChannel(
                    new NotificationChannel("a", "Antônio Live", NotificationManager.IMPORTANCE_LOW));
            b.setChannelId("a");
        }
        startForeground(1, b.build());
        trava = ((PowerManager) getSystemService(POWER_SERVICE))
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "livevoz:fundo");
        trava.acquire();
    }

    @Override public int onStartCommand(Intent i, int f, int id) { return START_NOT_STICKY; }

    @Override public void onTaskRemoved(Intent i) { stopSelf(); }

    @Override public void onDestroy() {
        if (trava != null && trava.isHeld()) trava.release();
    }
}
