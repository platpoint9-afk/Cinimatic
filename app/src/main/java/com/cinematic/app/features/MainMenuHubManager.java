package com.cinematic.app.features;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class MainMenuHubManager {

    public static class MainMenuItem {
        public final String id;
        public final String title;
        public final String subtitle;
        public final String iconResName;

        public MainMenuItem(String id, String title, String subtitle, String iconResName) {
            this.id = id;
            this.title = title;
            this.subtitle = subtitle;
            this.iconResName = iconResName;
        }
    }

    public static List<MainMenuItem> getImprovedMainMenu() {
        return new ArrayList<>(Arrays.asList(
                new MainMenuItem("player_folders", "المشغل والملفات", "Telegram • WhatsApp • المجلدات", "pro_ic_folders_hub"),
                new MainMenuItem("cinematic_journal", "CINEMATIC JOURNAL", "مصفوفة تقييمات IMDb للمسلسلات والملخصات", "pro_ic_rating_star"),
                new MainMenuItem("ai_studio", "استوديو الذكاء الاصطناعي", "تحليل المشاهد • عزل الصوت • ملخص الحلقات", "pro_ic_ai_scene"),
                new MainMenuItem("audio_picture_boost", "الصوت والصورة 200%", "تضخيم الصوت حتى 200% + تحسين HDR والسطوع", "pro_ic_volume_boost"),
                new MainMenuItem("continue_watching", "متابعة المشاهدة", "استئناف من آخر ثانية وتقييم الحلقات", "pro_ic_play")
        ));
    }
}
