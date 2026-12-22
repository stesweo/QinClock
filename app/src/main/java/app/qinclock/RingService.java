package app.qinclock;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.widget.Toast;

/**
 * Lives only while something is ringing: plays the alarm sound, vibrates, shows the full-screen
 * notification, and shuts itself down on snooze / dismiss / auto-silence.
 */
public class RingService extends Service {
    static final String ACTION_RING = "app.qinclock.RING";
    static final String ACTION_SNOOZE = "app.qinclock.SNOOZE";
    static final String ACTION_STOP = "app.qinclock.STOP";
    static final String ACTION_ENDED = "app.qinclock.ENDED";

    /** True while a ring is in progress; lets RingActivity close itself if it arrives late. */
    static volatile boolean active;

    private static final String CH_RING = "ring";
    private static final String CH_MISSED = "missed";
    private static final int N_RING = 1;
    private static final int N_MISSED = 2;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable giveUp = this::missed;

    private Ringtone ringtone;
    private Vibrator vibrator;
    private PowerManager.WakeLock wakeLock;
    private int type;
    private int id;

    @Override
    public IBinder onBind(Intent i) {
        return null;
    }

    @Override
    public int onStartCommand(Intent in, int flags, int startId) {
        String act = in == null ? null : in.getAction();
        if (ACTION_SNOOZE.equals(act)) {
            if (active) snooze();
            else stopSelf();
            return START_NOT_STICKY;
        }
        if (ACTION_STOP.equals(act)) {
            if (active) finishRing();
            else stopSelf();
            return START_NOT_STICKY;
        }
        if (!ACTION_RING.equals(act)) {
            stopSelf();
            return START_NOT_STICKY;
        }

        type = in.getIntExtra("type", Sched.TYPE_ALARM);
        id = in.getIntExtra("id", 0);

        if (type == Sched.TYPE_TIMER) {
            Store.timerSet(this, 0, Store.timerTotal(this), 0, 0);
        } else {
            Alarm al = Store.alarm(this, id);
            if (al != null && al.days == 0) {
                al.enabled = false; // one-shot alarms switch themselves off
                Store.upsert(this, al);
            }
            Sched.rescheduleAll(this); // arms the next occurrence of repeating alarms
        }

        startForeground(N_RING, ringNotification());
        startRinging();
        try {
            startActivity(uiIntent()); // works when we're in the foreground; else full-screen intent
        } catch (Exception ignored) {
            // background start blocked: the notification's full-screen intent covers it
        }
        return START_NOT_STICKY;
    }

    private Intent uiIntent() {
        return new Intent(this, RingActivity.class)
                .putExtra("type", type).putExtra("id", id)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
    }

    private String label() {
        if (type == Sched.TYPE_TIMER) return "Timer";
        Alarm al = Store.alarm(this, id);
        return al == null ? "Alarm" : "Alarm " + Fmt.time(this, al.hour, al.minute);
    }

    private Notification ringNotification() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        NotificationChannel ch = new NotificationChannel(CH_RING, "Alarms and timers",
                NotificationManager.IMPORTANCE_HIGH);
        ch.setSound(null, null);
        ch.enableVibration(false);
        nm.createNotificationChannel(ch);

        PendingIntent open = PendingIntent.getActivity(this, 0, uiIntent(),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification.Builder b = new Notification.Builder(this, CH_RING)
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle(label())
                .setContentText(type == Sched.TYPE_TIMER ? "Time's up" : "Tap to open")
                .setCategory(Notification.CATEGORY_ALARM)
                .setOngoing(true)
                .setContentIntent(open)
                .setFullScreenIntent(open, true);
        if (type == Sched.TYPE_ALARM) {
            b.addAction(0, "Snooze", serviceIntent(ACTION_SNOOZE, 1));
        }
        b.addAction(0, type == Sched.TYPE_ALARM ? "Dismiss" : "Stop", serviceIntent(ACTION_STOP, 2));
        return b.build();
    }

    private PendingIntent serviceIntent(String action, int req) {
        return PendingIntent.getService(this, req,
                new Intent(this, RingService.class).setAction(action), PendingIntent.FLAG_IMMUTABLE);
    }

    private void startRinging() {
        active = true;
        long silenceMs = Store.silenceMin(this) * 60000L;

        PowerManager pm = getSystemService(PowerManager.class);
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "qinclock:ring");
        wakeLock.acquire(silenceMs + 15000L);

        Uri uri = RingtoneManager.getActualDefaultRingtoneUri(this, RingtoneManager.TYPE_ALARM);
        if (uri == null) uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
        if (uri == null) uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE);
        if (uri != null) {
            ringtone = RingtoneManager.getRingtone(this, uri);
            if (ringtone != null) {
                ringtone.setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
                ringtone.setLooping(true);
                ringtone.play();
            }
        }

        if (Store.vibrate(this)) {
            vibrator = getSystemService(Vibrator.class);
            if (vibrator != null && vibrator.hasVibrator()) {
                vibrator.vibrate(VibrationEffect.createWaveform(new long[]{0, 700, 500}, 0));
            }
        }
        handler.postDelayed(giveUp, silenceMs);
    }

    private void snooze() {
        long when = System.currentTimeMillis() + Store.snoozeMin(this) * 60000L;
        Sched.snooze(this, id, when);
        Toast.makeText(this, "Snoozed " + Store.snoozeMin(this) + " min", Toast.LENGTH_SHORT).show();
        finishRing();
    }

    private void missed() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(CH_MISSED, "Missed alarms",
                NotificationManager.IMPORTANCE_LOW));
        PendingIntent open = PendingIntent.getActivity(this, 3, new Intent(this, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE);
        nm.notify(N_MISSED, new Notification.Builder(this, CH_MISSED)
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle(type == Sched.TYPE_TIMER ? "Timer finished" : "Missed " + label())
                .setContentIntent(open)
                .setAutoCancel(true)
                .build());
        finishRing();
    }

    private void cleanup() {
        active = false;
        handler.removeCallbacks(giveUp);
        if (ringtone != null) {
            ringtone.stop();
            ringtone = null;
        }
        if (vibrator != null) {
            vibrator.cancel();
            vibrator = null;
        }
        if (wakeLock != null && wakeLock.isHeld()) wakeLock.release();
        wakeLock = null;
    }

    @SuppressWarnings("deprecation")
    private void finishRing() {
        cleanup();
        stopForeground(true);
        sendBroadcast(new Intent(ACTION_ENDED).setPackage(getPackageName()));
        stopSelf();
    }

    @Override
    public void onDestroy() {
        cleanup();
        super.onDestroy();
    }
}
