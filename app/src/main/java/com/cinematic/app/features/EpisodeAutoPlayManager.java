package com.cinematic.app.features;

import java.util.List;

public class EpisodeAutoPlayManager {
    public static boolean isNearEnd(long positionMs, long durationMs, long thresholdMs) {
        if (durationMs <= 0L) return false;
        return (durationMs - positionMs) <= thresholdMs;
    }

    public static String getNextEpisode(List<String> playlist, int currentIndex) {
        if (playlist == null || currentIndex < 0) return null;
        int next = currentIndex + 1;
        return (next < playlist.size()) ? playlist.get(next) : null;
    }
}
