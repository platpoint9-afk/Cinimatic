package com.cinematic.app.features;

import android.app.Activity;
import android.content.Context;
import android.media.AudioManager;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;

public class MxSwipeGestureHandler {

    public interface GestureListener {
        void onVolumeChanged(int percent); // up to 200%
        void onBrightnessChanged(int percent); // 0..100%
        void onSeekPreview(long deltaMs);
        void onGestureEnd();
    }

    private float startX;
    private float startY;
    private boolean trackingVerticalRight = false; // Volume (up to 200%)
    private boolean trackingVerticalLeft = false;  // Brightness (0..100%)
    private boolean trackingHorizontal = false;
    private int currentVolumePercent = 100;
    private int currentBrightnessPercent = 70;

    private final Activity activity;
    private final AudioPictureAiEngine aiEngine;
    private final GestureListener listener;

    public MxSwipeGestureHandler(Activity activity, AudioPictureAiEngine aiEngine, GestureListener listener) {
        this.activity = activity;
        this.aiEngine = aiEngine;
        this.listener = listener;
        initCurrentValues();
    }

    private void initCurrentValues() {
        AudioManager am = (AudioManager) activity.getSystemService(Context.AUDIO_SERVICE);
        if (am != null) {
            int cur = am.getStreamVolume(AudioManager.STREAM_MUSIC);
            int max = Math.max(1, am.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
            currentVolumePercent = Math.round((cur / (float) max) * 100.0f);
        }
        WindowManager.LayoutParams lp = activity.getWindow().getAttributes();
        if (lp.screenBrightness >= 0f) {
            currentBrightnessPercent = Math.round(lp.screenBrightness * 100.0f);
        }
    }

    public boolean onTouch(View view, MotionEvent event) {
        int width = Math.max(1, view.getWidth());
        int height = Math.max(1, view.getHeight());

        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                startX = event.getX();
                startY = event.getY();
                trackingVerticalRight = false;
                trackingVerticalLeft = false;
                trackingHorizontal = false;
                return true;

            case MotionEvent.ACTION_MOVE:
                float dx = event.getX() - startX;
                float dy = event.getY() - startY;

                if (!trackingVerticalRight && !trackingVerticalLeft && !trackingHorizontal) {
                    if (Math.abs(dy) > 24 && Math.abs(dy) > Math.abs(dx)) {
                        // Right half swipe UP increases volume (up to 200%)
                        if (startX >= width * 0.5f) {
                            trackingVerticalRight = true;
                        } else {
                            // Left half swipe UP increases brightness (0..100%)
                            trackingVerticalLeft = true;
                        }
                    } else if (Math.abs(dx) > 30 && Math.abs(dx) > Math.abs(dy)) {
                        trackingHorizontal = true;
                    }
                }

                if (trackingVerticalRight) {
                    // Swipe up (negative dy) increases volume up to 200%
                    float deltaPercent = (-dy / (height * 0.6f)) * 200.0f;
                    int nextVol = Math.max(0, Math.min(200, Math.round(currentVolumePercent + deltaPercent)));
                    aiEngine.setVolumePercent(activity, nextVol);
                    if (listener != null) listener.onVolumeChanged(nextVol);
                } else if (trackingVerticalLeft) {
                    float deltaBright = (-dy / (height * 0.6f)) * 100.0f;
                    int nextBright = Math.max(1, Math.min(100, Math.round(currentBrightnessPercent + deltaBright)));
                    applyBrightness(nextBright);
                    if (listener != null) listener.onBrightnessChanged(nextBright);
                } else if (trackingHorizontal) {
                    long deltaMs = Math.round((dx / (float) width) * 60_000L);
                    if (listener != null) listener.onSeekPreview(deltaMs);
                }
                return true;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (trackingVerticalRight) {
                    currentVolumePercent = aiEngine.getBoostPercent();
                } else if (trackingVerticalLeft) {
                    currentBrightnessPercent = getCurrentBrightnessPercent();
                }
                trackingVerticalRight = false;
                trackingVerticalLeft = false;
                trackingHorizontal = false;
                if (listener != null) listener.onGestureEnd();
                return true;
        }
        return false;
    }

    private void applyBrightness(int percent) {
        Window window = activity.getWindow();
        WindowManager.LayoutParams lp = window.getAttributes();
        lp.screenBrightness = Math.max(0.01f, Math.min(1.0f, percent / 100.0f));
        window.setAttributes(lp);
    }

    private int getCurrentBrightnessPercent() {
        float b = activity.getWindow().getAttributes().screenBrightness;
        return (b < 0f) ? currentBrightnessPercent : Math.round(b * 100.0f);
    }
}
