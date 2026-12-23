package mk.finki.ukim.lost_and_found.service.domain.impl;

import mk.finki.ukim.lost_and_found.model.domain.FoundItem;
import mk.finki.ukim.lost_and_found.model.domain.FoundItemImage;
import mk.finki.ukim.lost_and_found.model.domain.LostItem;
import mk.finki.ukim.lost_and_found.model.domain.LostItemImage;
import mk.finki.ukim.lost_and_found.service.domain.ItemMatchingService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

@Service
public class ItemMatchingServiceImpl implements ItemMatchingService {

    private static final double EMBEDDING_WEIGHT = 0.75;
    private static final double LOCATION_WEIGHT = 0.15;
    private static final double DATE_WEIGHT = 0.10;
    private static final long MAX_DATE_WINDOW_DAYS = 30L;

    // Share of the "embedding" part that comes from image similarity (the rest is text)
    private final double imageWeight;
    // CLIP image-to-image cosine of unrelated photos is already high, so rescale from this floor to 1
    private final double imageFloor;

    public ItemMatchingServiceImpl(@Value("${matching.image.weight:0.4}") double imageWeight,
                                   @Value("${matching.image.floor:0.5}") double imageFloor) {
        this.imageWeight = imageWeight;
        this.imageFloor = imageFloor;
    }

    @Override
    public List<FoundMatchResult> findMatchesForLostItem(LostItem target, List<FoundItem> candidates, int limit) {
        if (target == null || candidates == null || candidates.isEmpty()) {
            return List.of();
        }

        Instant targetDate = target.getDateLost() != null ? target.getDateLost() : target.getDatePosted();
        List<double[]> targetImages = imageVectors(target.getImages(), LostItemImage::getEmbedding);

        return candidates.stream()
                .filter(Objects::nonNull)
                .map(candidate -> {
                    Double text = textSimilarity(target.getEmbedding(), candidate.getEmbedding());
                    Double image = imageSimilarity(targetImages,
                            imageVectors(candidate.getImages(), FoundItemImage::getEmbedding));
                    if (text == null && image == null) {
                        return null; // nothing comparable
                    }

                    double semantic = blend(text, image);
                    Instant candidateDate = candidate.getDateFound() != null ? candidate.getDateFound() : candidate.getDatePosted();
                    double totalScore = computeTotalScore(
                            semantic,
                            target.getLocationLost(), candidate.getLocationFound(),
                            targetDate, candidateDate
                    );
                    return new FoundMatchResult(candidate, semantic, image, totalScore);
                })
                .filter(Objects::nonNull)
                .sorted(Comparator.comparingDouble(FoundMatchResult::totalScore).reversed())
                .limit(Math.max(0, limit))
                .toList();
    }

    @Override
    public List<LostMatchResult> findMatchesForFoundItem(FoundItem target, List<LostItem> candidates, int limit) {
        if (target == null || candidates == null || candidates.isEmpty()) {
            return List.of();
        }

        Instant targetDate = target.getDateFound() != null ? target.getDateFound() : target.getDatePosted();
        List<double[]> targetImages = imageVectors(target.getImages(), FoundItemImage::getEmbedding);

        return candidates.stream()
                .filter(Objects::nonNull)
                .map(candidate -> {
                    Double text = textSimilarity(target.getEmbedding(), candidate.getEmbedding());
                    Double image = imageSimilarity(targetImages,
                            imageVectors(candidate.getImages(), LostItemImage::getEmbedding));
                    if (text == null && image == null) {
                        return null;
                    }

                    double semantic = blend(text, image);
                    Instant candidateDate = candidate.getDateLost() != null ? candidate.getDateLost() : candidate.getDatePosted();
                    double totalScore = computeTotalScore(
                            semantic,
                            target.getLocationFound(), candidate.getLocationLost(),
                            targetDate, candidateDate
                    );
                    return new LostMatchResult(candidate, semantic, image, totalScore);
                })
                .filter(Objects::nonNull)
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

    /** Text cosine similarity, or null if either item has no (compatible) text embedding. */
    private Double textSimilarity(double[] a, double[] b) {
        if (!hasValidEmbedding(a) || !hasValidEmbedding(b) || a.length != b.length) {
            return null;
        }
        return cosineSimilarity(a, b);
    }

    /** Best cosine over all image pairs, rescaled to 0..1. Null if either side has no embedded images. */
    private Double imageSimilarity(List<double[]> a, List<double[]> b) {
        double best = -1;
        boolean compared = false;

        for (double[] x : a) {
            for (double[] y : b) {
                if (x.length != y.length) {
                    continue;
                }
                best = Math.max(best, cosineSimilarity(x, y));
                compared = true;
            }
        }
        if (!compared) {
            return null;
        }
        double rescaled = (best - imageFloor) / (1 - imageFloor);
        return Math.max(0.0, Math.min(1.0, rescaled));
    }

    private double blend(Double text, Double image) {
        if (text == null) {
            return image;
        }
        if (image == null) {
            return text;
        }
        return (1 - imageWeight) * text + imageWeight * image;
    }

    private <I> List<double[]> imageVectors(Collection<I> images, Function<I, double[]> getter) {
        if (images == null) {
            return List.of();
        }
        return images.stream()
                .map(getter)
                .filter(this::hasValidEmbedding)
                .toList();
    }

    private double computeTotalScore(
            double semanticSimilarity,
            String targetLocation,
            String candidateLocation,
            Instant targetDate,
            Instant candidateDate
    ) {
        double locationScore = locationSimilarityScore(targetLocation, candidateLocation);
        double dateScore = dateProximityScore(targetDate, candidateDate, MAX_DATE_WINDOW_DAYS);

        return (semanticSimilarity * EMBEDDING_WEIGHT)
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