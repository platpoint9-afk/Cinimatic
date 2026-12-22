package com.cinematic.app.features;

import androidx.media3.common.Player;

public class FrameStepController {
    private final long frameDurationMs;

    public FrameStepController(float fps) {
        float safeFps = (fps > 1.0f) ? fps : 24.0f;
        this.frameDurationMs = Math.max(16L, Math.round(1000.0f / safeFps));
    }

    public void stepForward(Player player) {
        if (player == null) return;
        player.pause();
        long target = Math.min(player.getDuration(), player.getCurrentPosition() + frameDurationMs);
        player.seekTo(Math.max(0L, target));
    }

    public void stepBackward(Player player) {
        if (player == null) return;
        player.pause();
        long target = Math.max(0L, player.getCurrentPosition() - frameDurationMs);
        player.seekTo(target);
    }
}
