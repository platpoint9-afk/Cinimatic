package com.cinematic.app.features;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ImdbSeasonMatrixManager {

    public static class TopEpisodeItem {
        public final int rank;
        public final String title;
        public final String seasonEpisodeTag; // e.g. S6E7
        public final float rating;

        public TopEpisodeItem(int rank, String title, String seasonEpisodeTag, float rating) {
            this.rank = rank;
            this.title = title;
            this.seasonEpisodeTag = seasonEpisodeTag;
            this.rating = rating;
        }
    }

    public static class RatingTier {
        public final String label;
        public final String colorHex;
        public final float minScore;

        public RatingTier(String label, String colorHex, float minScore) {
            this.label = label;
            this.colorHex = colorHex;
            this.minScore = minScore;
        }
    }

    public static List<RatingTier> getLegendTiers() {
        List<RatingTier> tiers = new ArrayList<>();
        tiers.add(new RatingTier("Absolute Cinema", "#2563EB", 9.5f));
        tiers.add(new RatingTier("Awesome", "#15803D", 8.8f));
        tiers.add(new RatingTier("Great", "#16A34A", 8.0f));
        tiers.add(new RatingTier("Good", "#CA8A04", 7.0f));
        tiers.add(new RatingTier("Average", "#EA580C", 0.0f));
        return tiers;
    }

    // Color badge matching SeriesGraph / IMDb episode heatmap style
    public static String resolveBadgeColorHex(float score) {
        if (score >= 9.5f) return "#2563EB"; // Blue - Absolute Cinema
        if (score >= 8.8f) return "#15803D"; // Deep Green - Awesome
        if (score >= 8.0f) return "#16A34A"; // Green - Great
        if (score >= 7.0f) return "#CA8A04"; // Amber - Good
        return "#EA580C";                    // Orange - Average
    }

    // grid[seasonIndex][episodeIndex] -> rating out of 10.0 (or null if episode not present in that season)
    public static float computeSeasonAverage(List<Float> seasonScores) {
        if (seasonScores == null || seasonScores.isEmpty()) return 0.0f;
        float sum = 0.0f;
        int count = 0;
        for (Float s : seasonScores) {
            if (s != null && s > 0.0f) {
                sum += s;
                count++;
            }
        }
        if (count == 0) return 0.0f;
        return Math.round((sum / count) * 10.0f) / 10.0f;
    }

    public static String formatScoreOneDecimal(float score) {
        float rounded = Math.round(score * 10.0f) / 10.0f;
        return String.format(Locale.US, "%.1f", rounded);
    }

    public static List<TopEpisodeItem> buildTopRatedEpisodes(Map<String, Float> tagToRating, Map<String, String> tagToTitle) {
        List<Map.Entry<String, Float>> entries = new ArrayList<>(tagToRating.entrySet());
        entries.sort((a, b) -> Float.compare(b.getValue(), a.getValue()));

        List<TopEpisodeItem> topList = new ArrayList<>();
        int rank = 1;
        for (Map.Entry<String, Float> e : entries) {
            String tag = e.getKey();
            String title = tagToTitle.containsKey(tag) ? tagToTitle.get(tag) : tag;
            topList.add(new TopEpisodeItem(rank++, title, tag, e.getValue()));
            if (topList.size() >= 6) break;
        }
        return topList;
    }

    public static Map<String, Float> sampleBetterCallSaulRatings() {
        Map<String, Float> map = new LinkedHashMap<>();
        map.put("S6E7", 9.9f);
        map.put("S6E13", 9.8f);
        map.put("S5E8", 9.7f);
        map.put("S3E5", 9.7f);
        map.put("S5E9", 9.7f);
        map.put("S6E8", 9.8f);
        return map;
    }
}
