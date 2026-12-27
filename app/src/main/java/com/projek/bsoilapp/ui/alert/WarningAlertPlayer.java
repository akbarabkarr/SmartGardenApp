package com.projek.bsoilapp.ui.alert;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.media.ToneGenerator;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;

import com.projek.bsoilapp.model.SoilCondition;

/**
 * Plays an alarm/ringtone and vibration pattern for wet and flood warnings.
 * The alert repeats only while the warning dialog is active and is always
 * stopped when the dialog closes or the activity leaves the foreground.
 */
public final class WarningAlertPlayer {

    private static final long WET_REPEAT_MS = 2_000L;
    private static final long FLOOD_REPEAT_MS = 1_200L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Ringtone ringtone;
    private ToneGenerator toneGenerator;
    private Vibrator vibrator;
    private SoilCondition currentCondition;
    private Runnable pattern;

    public void start(Context context, SoilCondition condition) {
        stop();
        if (context == null || (condition != SoilCondition.BASAH && condition != SoilCondition.BANJIR)) {
            return;
        }
        Context appContext = context.getApplicationContext();
        currentCondition = condition;
        boolean flood = condition == SoilCondition.BANJIR;
        initSound(appContext, flood);
        initVibrator(appContext);
        playPattern();
    }

    public boolean isPlaying() {
        return currentCondition != null;
    }

    public void stop() {
        currentCondition = null;
        if (pattern != null) {
            handler.removeCallbacks(pattern);
            pattern = null;
        }
        if (vibrator != null) {
            try {
                vibrator.cancel();
            } catch (RuntimeException ignored) {
                // Vibration hardware may be unavailable.
            }
        }
        if (ringtone != null) {
            try {
                ringtone.stop();
            } catch (RuntimeException ignored) {
                // Ringtone may already have stopped.
            }
            ringtone = null;
        }
        if (toneGenerator != null) {
            try {
                toneGenerator.stopTone();
            } catch (RuntimeException ignored) {
                // Tone may already have finished.
            }
            toneGenerator.release();
            toneGenerator = null;
        }
    }

    private void initSound(Context context, boolean flood) {
        ringtone = loadRingtone(context, flood);
        if (ringtone == null) {
            initTone();
        }
    }

    private Ringtone loadRingtone(Context context, boolean flood) {
        int primaryType = flood
                ? RingtoneManager.TYPE_ALARM
                : RingtoneManager.TYPE_RINGTONE;
        int fallbackType = flood
                ? RingtoneManager.TYPE_RINGTONE
                : RingtoneManager.TYPE_ALARM;
        Uri uri = RingtoneManager.getDefaultUri(primaryType);
        if (uri == null) {
            uri = RingtoneManager.getDefaultUri(fallbackType);
        }
        if (uri == null) {
            return null;
        }
        try {
            Ringtone loaded = RingtoneManager.getRingtone(context, uri);
            if (loaded != null) {
                loaded.setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build());
            }
            return loaded;
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    private void initTone() {
        try {
            toneGenerator = new ToneGenerator(AudioManager.STREAM_ALARM, 90);
        } catch (RuntimeException ignored) {
            toneGenerator = null;
        }
    }

    private void initVibrator(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            VibratorManager manager =
                    (VibratorManager) context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
            vibrator = manager == null ? null : manager.getDefaultVibrator();
        } else {
            vibrator = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
        }
    }

    private void playPattern() {
        final SoilCondition condition = currentCondition;
        if (condition == null) {
            return;
        }
        final boolean flood = condition == SoilCondition.BANJIR;
        playSound(flood);
        vibrate(flood);
        final long repeatMs = flood ? FLOOD_REPEAT_MS : WET_REPEAT_MS;
        pattern = new Runnable() {
            @Override
            public void run() {
                if (currentCondition != condition) {
                    return;
                }
                playSound(flood);
                vibrate(flood);
                handler.postDelayed(this, repeatMs);
            }
        };
        handler.postDelayed(pattern, repeatMs);
    }

    private void playSound(boolean flood) {
        if (ringtone != null) {
            try {
                if (!ringtone.isPlaying()) {
                    ringtone.play();
                }
                return;
            } catch (RuntimeException ignored) {
                Ringtone broken = ringtone;
                ringtone = null;
                try {
                    broken.stop();
                } catch (RuntimeException ignoredStop) {
                    // Ignore a ringtone that is already stopped.
                }
                initTone();
            }
        }
        if (toneGenerator == null) {
            return;
        }
        try {
            if (flood) {
                toneGenerator.startTone(ToneGenerator.TONE_CDMA_EMERGENCY_RINGBACK, 450);
            } else {
                toneGenerator.startTone(ToneGenerator.TONE_PROP_BEEP2, 250);
            }
        } catch (RuntimeException ignored) {
            // Keep vibration running even if audio cannot start.
        }
    }

    private void vibrate(boolean flood) {
        if (vibrator == null || !vibrator.hasVibrator()) {
            return;
        }
        try {
            if (flood) {
                long[] pattern = new long[]{0L, 350L, 120L, 350L};
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1));
                } else {
                    vibrator.vibrate(pattern, -1);
                }
            } else {
                long[] pattern = new long[]{0L, 160L, 120L, 160L};
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1));
                } else {
                    vibrator.vibrate(pattern, -1);
                }
            }
        } catch (RuntimeException ignored) {
            // Vibration permission or hardware may be unavailable.
        }
    }
}
