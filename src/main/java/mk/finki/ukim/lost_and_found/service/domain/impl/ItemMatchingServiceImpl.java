package mk.finki.ukim.lost_and_found.service.domain.impl;

import mk.finki.ukim.lost_and_found.model.domain.FoundItem;
import mk.finki.ukim.lost_and_found.model.domain.LostItem;
import mk.finki.ukim.lost_and_found.service.domain.ItemMatchingService;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

@Service
public class ItemMatchingServiceImpl implements ItemMatchingService {

    private static final double EMBEDDING_WEIGHT = 0.75;
    private static final double LOCATION_WEIGHT = 0.15;
    private static final double DATE_WEIGHT = 0.10;
    private static final long MAX_DATE_WINDOW_DAYS = 30L;

    @Override
    public List<FoundMatchResult> findMatchesForLostItem(LostItem target, List<FoundItem> candidates, int limit) {
        if (target == null || !hasValidEmbedding(target.getEmbedding()) || candidates == null || candidates.isEmpty()) {
            return List.of();
        }

        Instant targetDate = target.getDateLost() != null ? target.getDateLost() : target.getDatePosted();

        return candidates.stream()
                .filter(Objects::nonNull)
                .filter(c -> hasValidEmbedding(c.getEmbedding()))
                .map(candidate -> {
                    double similarity = cosineSimilarity(target.getEmbedding(), candidate.getEmbedding());
                    Instant candidateDate = candidate.getDateFound() != null ? candidate.getDateFound() : candidate.getDatePosted();

                    double totalScore = computeTotalScore(
                            similarity,
                            target.getLocationLost(), candidate.getLocationFound(),
                            targetDate, candidateDate
                    );
                    return new FoundMatchResult(candidate, similarity, totalScore);
                })
                .sorted(Comparator.comparingDouble(FoundMatchResult::totalScore).reversed())
                .limit(Math.max(0, limit))
                .toList();
    }

    @Override
    public List<LostMatchResult> findMatchesForFoundItem(FoundItem target, List<LostItem> candidates, int limit) {
        if (target == null || !hasValidEmbedding(target.getEmbedding()) || candidates == null || candidates.isEmpty()) {
            return List.of();
        }

        Instant targetDate = target.getDateFound() != null ? target.getDateFound() : target.getDatePosted();

        return candidates.stream()
                .filter(Objects::nonNull)
                .filter(c -> hasValidEmbedding(c.getEmbedding()))
                .map(candidate -> {
                    double similarity = cosineSimilarity(target.getEmbedding(), candidate.getEmbedding());
                    Instant candidateDate = candidate.getDateLost() != null ? candidate.getDateLost() : candidate.getDatePosted();

                    double totalScore = computeTotalScore(
                            similarity,
                            target.getLocationFound(), candidate.getLocationLost(),
                            targetDate, candidateDate
                    );
                    return new LostMatchResult(candidate, similarity, totalScore);
                })
                .sorted(Comparator.comparingDouble(LostMatchResult::totalScore).reversed())
                .limit(Math.max(0, limit))
                .toList();
    }

    @Override
    public double cosineSimilarity(double[] a, double[] b) {
        if (a == null || b == null) {
            return 0.0;
        }
        if (a.length != b.length) {
            throw new IllegalArgumentException("Vector dimension mismatch: " + a.length + " vs " + b.length);
        }

        double dot = 0.0;
        double normA = 0.0;
        double normB = 0.0;

        for (int i = 0; i < a.length; i++) {
            dot += a[i] * b[i];
            normA += a[i] * a[i];
            normB += b[i] * b[i];
        }

        if (normA == 0.0 || normB == 0.0) {
            return 0.0;
        }
        return dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }

    private double computeTotalScore(
            double cosineSimilarity,
            String targetLocation,
            String candidateLocation,
            Instant targetDate,
            Instant candidateDate
    ) {
        double locationScore = locationSimilarityScore(targetLocation, candidateLocation);
        double dateScore = dateProximityScore(targetDate, candidateDate, MAX_DATE_WINDOW_DAYS);

        return (cosineSimilarity * EMBEDDING_WEIGHT)
                + (locationScore * LOCATION_WEIGHT)
                + (dateScore * DATE_WEIGHT);
    }

    private double locationSimilarityScore(String loc1, String loc2) {
        if (loc1 == null || loc2 == null || loc1.isBlank() || loc2.isBlank()) {
            return 0.0;
        }
        String a = loc1.trim().toLowerCase();
        String b = loc2.trim().toLowerCase();

        if (a.equals(b)) {
            return 1.0;
        }
        if (a.contains(b) || b.contains(a)) {
            return 0.6;
        }
        return 0.0;
    }

    private double dateProximityScore(Instant first, Instant second, long maxWindowDays) {
        if (first == null || second == null || maxWindowDays <= 0) {
            return 0.0;
        }
        long daysDiff = Math.abs(Duration.between(first, second).toDays());
        if (daysDiff >= maxWindowDays) {
            return 0.0;
        }
        return 1.0 - ((double) daysDiff / maxWindowDays);
    }

    private boolean hasValidEmbedding(double[] embedding) {
        return embedding != null && embedding.length > 0;
    }
}
