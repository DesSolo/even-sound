package lan.home.tvlevel;

import android.app.*;
import android.content.*;
import android.media.audiofx.AudioEffect;
import android.media.audiofx.DynamicsProcessing;
import android.media.audiofx.DynamicsProcessing.Limiter;
import android.os.*;
import android.util.Log;
import java.io.*;

public final class Level extends Service {
    private static final String TAG = "TvLevel", CHANNEL = "processing";
    static final String[] NAMES = {"Выключено", "Баланс", "Ночь"};
    private final Handler timer = new Handler(Looper.getMainLooper());
    private DynamicsProcessing effect;
    private static int active;
    private static boolean failed;
    private int mode;

    static int saved(Context c) {
        return c.getSharedPreferences("settings", 0).getInt("mode", 0);
    }

    static String status() {
        return failed ? "Нет связи с аудиосистемой. Повторяем подключение…"
                : active == 0 ? NAMES[0] : "Включено  ·  " + NAMES[active];
    }

    @Override public IBinder onBind(Intent intent) { return null; }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        mode = saved(this);
        if (intent != null) mode = intent.getIntExtra("mode", mode);
        if (mode < 0 || mode >= NAMES.length) mode = saved(this);
        getSharedPreferences("settings", 0).edit().putInt("mode", mode).apply();
        timer.removeCallbacksAndMessages(null);
        if (mode == 0) {
            detach();
            failed = false;
            stopForeground(true);
            stopSelf();
            return START_NOT_STICKY;
        }
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(CHANNEL, "Обработка звука",
                NotificationManager.IMPORTANCE_LOW));
        PendingIntent panel = PendingIntent.getActivity(this, 0, new Intent(this, Panel.class),
                PendingIntent.FLAG_IMMUTABLE);
        startForeground(1, new Notification.Builder(this, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_lock_silent_mode_off)
                .setContentTitle("Ровный звук").setContentText(NAMES[mode])
                .setOngoing(true).setContentIntent(panel).build());
        if (active != mode) detach();
        check();
        return START_STICKY;
    }

    // One linked stereo stage preserves the relative levels of the two channels.
    private Limiter preset() {
        return mode == 2 ? new Limiter(true, true, 0, 3f, 380f, 5f, -29f, 3f)
                         : new Limiter(true, true, 0, 4f, 300f, 3f, -24f, 2f);
    }

    private void check() {
        try {
            if (effect == null) {
                DynamicsProcessing.Config cfg = new DynamicsProcessing.Config.Builder(
                        DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                        2, false, 0, false, 0, false, 0, true)
                        .setPreferredFrameDuration(10f).setLimiterAllChannelsTo(preset()).build();
                effect = new DynamicsProcessing(0, 0, cfg);
                if (effect.setEnabled(true) != AudioEffect.SUCCESS)
                    throw new IllegalStateException("Cannot enable output effect");
            }
            if (!effect.hasControl() || !effect.getEnabled() || effect.getChannelCount() < 1)
                throw new IllegalStateException("Output effect unavailable");
            for (int i = 0; i < effect.getChannelCount(); i++) {
                Limiter l = effect.getLimiterByChannelIndex(i);
                if (!l.isEnabled() || l.getThreshold() != preset().getThreshold()
                        || l.getRatio() != preset().getRatio() || l.getPostGain() != preset().getPostGain())
                    throw new IllegalStateException("Profile mismatch on channel " + i);
            }
            active = mode;
            failed = false;
        } catch (RuntimeException e) {
            if (!failed) Log.e(TAG, "Audio configuration failed", e);
            failed = true;
            detach();
        }
        timer.postDelayed(this::check, failed ? 15000 : 60000);
    }

    private void detach() {
        active = 0;
        if (effect != null) {
            effect.release();
            effect = null;
        }
    }

    @Override public void onDestroy() {
        timer.removeCallbacksAndMessages(null);
        detach();
        failed = false;
        super.onDestroy();
    }

    @Override protected void dump(FileDescriptor fd, PrintWriter out, String[] args) {
        out.println("mode=" + mode + " active=" + active + " saved=" + saved(this));
        if (effect == null) return;
        out.println("session=0 enabled=" + effect.getEnabled() + " control=" + effect.hasControl());
        for (int i = 0; i < effect.getChannelCount(); i++)
            out.println("channel=" + i + " " + effect.getLimiterByChannelIndex(i));
    }
}
