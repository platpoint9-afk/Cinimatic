package com.cinematic.app.features;

import androidx.media3.common.Player;

public class AbRepeatManager {
    private long pointA = -1L;
    private long pointB = -1L;
    private boolean enabled = false;

    public void setPointA(long positionMs) {
        this.pointA = Math.max(0L, positionMs);
        if (pointB != -1L && pointB <= pointA) {
            pointB = -1L;
            enabled = false;
        }
    }

    public void setPointB(long positionMs) {
        if (pointA != -1L && positionMs > pointA) {
            this.pointB = positionMs;
            this.enabled = true;
        }
    }

    public void clear() {
        pointA = -1L;
        pointB = -1L;
        enabled = false;
    }

    public boolean isEnabled() { return enabled; }
    public long getPointA() { return pointA; }
    public long getPointB() { return pointB; }

    public void checkAndLoop(Player player) {
        if (!enabled || player == null || pointA < 0 || pointB <= pointA) return;
        long pos = player.getCurrentPosition();
        if (pos >= pointB) {
            player.seekTo(pointA);
        }
    }
}
