package com.cinematic.app;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "video_records")
public class VideoRecord {
    @PrimaryKey @NonNull public String videoKey = "";
    public String uri = "";
    public String title = "";
    public long positionMs = 0;
    public long durationMs = 0;
    public long updatedAt = 0;
    public boolean completed = false;
    public boolean resumeExcluded = false;
    public float speed = 1f;
    public String subtitleUri = "";
    public String audioMode = "Original";
    public float dialogueStrength = 0.5f;
    public String videoPreset = "Natural";
    public float brightness = 0f;
    public float contrast = 1f;
    public float saturation = 1f;
    public long introStartMs = -1;
    public long introEndMs = -1;
    public long outroStartMs = -1;
    public long outroEndMs = -1;
}
