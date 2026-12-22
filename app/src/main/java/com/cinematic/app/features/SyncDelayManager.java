package com.cinematic.app.features;

public class SyncDelayManager {
    private long audioDelayMs = 0L;
    private long subtitleDelayMs = 0L;

    public void adjustAudioDelay(long deltaMs) {
        audioDelayMs = Math.max(-5000L, Math.min(5000L, audioDelayMs + deltaMs));
    }

    public void adjustSubtitleDelay(long deltaMs) {
        subtitleDelayMs = Math.max(-10000L, Math.min(10000L, subtitleDelayMs + deltaMs));
    }

    public void resetAll() {
        audioDelayMs = 0L;
        subtitleDelayMs = 0L;
    }

    public long getAudioDelayMs() { return audioDelayMs; }
    public long getSubtitleDelayMs() { return subtitleDelayMs; }
}
