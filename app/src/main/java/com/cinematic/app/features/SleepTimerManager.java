package com.cinematic.app.features;

import android.os.Handler;
import android.os.Looper;
import androidx.media3.common.Player;

public class SleepTimerManager {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable pendingTask;
    private long endTimeMs = 0L;

    public void startMinutes(int minutes, final Player player, final Runnable onFinished) {
        cancel();
        if (minutes <= 0 || player == null) return;
        long delayMs = minutes * 60_000L;
        endTimeMs = System.currentTimeMillis() + delayMs;
        pendingTask = () -> {
            player.pause();
            endTimeMs = 0L;
            if (onFinished != null) onFinished.run();
        };
        handler.postDelayed(pendingTask, delayMs);
    }

    public void cancel() {
        if (pendingTask != null) {
            handler.removeCallbacks(pendingTask);
            pendingTask = null;
        }
        endTimeMs = 0L;
    }

    public long getRemainingMs() {
        if (endTimeMs <= 0L) return 0L;
        return Math.max(0L, endTimeMs - System.currentTimeMillis());
    }
}
