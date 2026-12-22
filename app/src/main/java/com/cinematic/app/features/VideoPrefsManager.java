package com.cinematic.app.features;

import android.content.Context;
import android.content.SharedPreferences;

public class VideoPrefsManager {
    private final SharedPreferences prefs;

    public VideoPrefsManager(Context context) {
        this.prefs = context.getSharedPreferences("cinematic_video_prefs", Context.MODE_PRIVATE);
    }

    public void saveSpeed(String videoKey, float speed) {
        prefs.edit().putFloat(videoKey + "_speed", speed).apply();
    }

    public float loadSpeed(String videoKey) {
        return prefs.getFloat(videoKey + "_speed", 1.0f);
    }

    public void savePosition(String videoKey, long positionMs) {
        prefs.edit().putLong(videoKey + "_pos", Math.max(0L, positionMs)).apply();
    }

    public long loadPosition(String videoKey) {
        return prefs.getLong(videoKey + "_pos", 0L);
    }

    public void saveSubtitleDelay(String videoKey, long delayMs) {
        prefs.edit().putLong(videoKey + "_sub_delay", delayMs).apply();
    }

    public long loadSubtitleDelay(String videoKey) {
        return prefs.getLong(videoKey + "_sub_delay", 0L);
    }
}
