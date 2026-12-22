package com.cinematic.app.features;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class PlayerFolderHubManager {

    public static class FolderSource {
        public final String id;
        public final String title;
        public final String relativePath;
        public final boolean isDefaultEntry;

        public FolderSource(String id, String title, String relativePath, boolean isDefaultEntry) {
            this.id = id;
            this.title = title;
            this.relativePath = relativePath;
            this.isDefaultEntry = isDefaultEntry;
        }
    }

    // Opens immediately with Telegram, WhatsApp, and key video folders when entering Player/Media Hub
    public static List<FolderSource> getDefaultPlayerFolders() {
        return new ArrayList<>(Arrays.asList(
                new FolderSource("telegram", "Telegram", "Telegram/Telegram Video", true),
                new FolderSource("whatsapp", "WhatsApp", "WhatsApp/Media/WhatsApp Video", true),
                new FolderSource("movies", "Movies & Cinema", "Movies", false),
                new FolderSource("series", "TV Series & Episodes", "Series", false),
                new FolderSource("downloads", "Downloads", "Download", false),
                new FolderSource("camera", "Camera & Captures", "DCIM/Camera", false)
        ));
    }
}
