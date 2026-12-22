package com.cinematic.app.features;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class EpisodeRatingManager {

    public static class EpisodeReview {
        public final String episodeId;
        public final String episodeTitle;
        public float ratingOutOfTen; // Supports decimals, e.g. 8.5, 9.2
        public String notes;
        public final List<String> episodeScreenshots = new ArrayList<>();
        public final Map<String, String> episodeMeta = new LinkedHashMap<>();

        public EpisodeReview(String episodeId, String episodeTitle) {
            this.episodeId = episodeId;
            this.episodeTitle = episodeTitle;
            this.ratingOutOfTen = 8.0f;
            this.notes = "";
        }

        public String getFormattedScore() {
            float clamped = Math.max(0.0f, Math.min(10.0f, ratingOutOfTen));
            float rounded = Math.round(clamped * 10.0f) / 10.0f;
            return String.format(Locale.US, "%.1f / 10", rounded);
        }
    }

    private final Map<String, EpisodeReview> reviewsByEpisode = new LinkedHashMap<>();

    public EpisodeReview getOrCreateReview(String episodeId, String episodeTitle, String seriesName, String seasonEpCode) {
        EpisodeReview review = reviewsByEpisode.get(episodeId);
        if (review == null) {
            review = new EpisodeReview(episodeId, episodeTitle);
            review.episodeMeta.put("Episode", episodeTitle);
            if (seriesName != null) review.episodeMeta.put("Series", seriesName);
            if (seasonEpCode != null) review.episodeMeta.put("Code", seasonEpCode);
            reviewsByEpisode.put(episodeId, review);
        }
        return review;
    }

    public void attachScreenshotToEpisode(String episodeId, String episodeTitle, String screenshotUriOrPath) {
        EpisodeReview review = getOrCreateReview(episodeId, episodeTitle, null, null);
        if (screenshotUriOrPath != null && !review.episodeScreenshots.contains(screenshotUriOrPath)) {
            review.episodeScreenshots.add(screenshotUriOrPath);
        }
    }

    public void setDecimalRating(String episodeId, String episodeTitle, float scoreOutOfTen, String notes) {
        EpisodeReview review = getOrCreateReview(episodeId, episodeTitle, null, null);
        review.ratingOutOfTen = Math.max(0.0f, Math.min(10.0f, Math.round(scoreOutOfTen * 10.0f) / 10.0f));
        if (notes != null) review.notes = notes;
    }

    public EpisodeReview getReview(String episodeId) {
        return reviewsByEpisode.get(episodeId);
    }
}
