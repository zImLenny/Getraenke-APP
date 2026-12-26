package de.getraenke.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.DateFormat;
import java.util.Date;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/** Pingt den Server regelmäßig. Render Free schläft nach 15 Minuten ohne Anfrage. */
public class KeepAwakeService extends Service {
    private static final long INTERVAL_MIN = 13; // 2 Minuten Puffer vor dem Schlafmodus
    private static final long RETRY_MIN = 1;
    private static final String CHANNEL = "wach";
    private static final int NOTE_ID = 1;

    private ScheduledExecutorService timer;
    private PowerManager.WakeLock lock;

    @Override
    public void onCreate() {
        super.onCreate();
        if (Build.VERSION.SDK_INT >= 26) {
            getSystemService(NotificationManager.class).createNotificationChannel(
                    new NotificationChannel(CHANNEL, "Server wach halten", NotificationManager.IMPORTANCE_LOW));
        }
        startForeground(NOTE_ID, note("Startet …"));
        // Hält nur die CPU wach, nicht den Bildschirm. Sonst verpasst der Timer im Ruhemodus Pings.
        lock = ((PowerManager) getSystemService(POWER_SERVICE)).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "getraenke:wach");
        lock.acquire();
        timer = Executors.newSingleThreadScheduledExecutor();
        timer.execute(this::ping);
    }

    private void ping() {
        boolean ok;
        try {
            HttpURLConnection c = (HttpURLConnection) new URL(MainActivity.savedUrl(this) + "/api/config").openConnection();
            c.setConnectTimeout(30000);
            c.setReadTimeout(90000); // Aufwachen dauert bei Render bis zu 1 Minute.
            ok = c.getResponseCode() == 200;
            c.disconnect();
        } catch (Exception e) {
            ok = false;
        }
        String time = DateFormat.getTimeInstance(DateFormat.SHORT).format(new Date());
        getSystemService(NotificationManager.class).notify(NOTE_ID,
                note(ok ? "Letzter Ping " + time + ": OK" : "Ping " + time + " fehlgeschlagen. Neuer Versuch in 1 Minute."));
        if (!timer.isShutdown()) timer.schedule(this::ping, ok ? INTERVAL_MIN : RETRY_MIN, TimeUnit.MINUTES);
    }

    private Notification note(String text) {
        PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, CHANNEL) : new Notification.Builder(this);
        return b.setSmallIcon(android.R.drawable.stat_notify_sync)
                .setContentTitle("Server wird wach gehalten")
                .setContentText(text)
                .setContentIntent(open)
                .setOngoing(true)
                .build();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        timer.shutdownNow();
        if (lock.isHeld()) lock.release();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
