package mk.finki.ukim.lost_and_found.service.domain;

import mk.finki.ukim.lost_and_found.model.domain.FoundItem;
import mk.finki.ukim.lost_and_found.model.domain.LostItem;

import java.util.List;

public interface ItemMatchingService {

    List<FoundMatchResult> findMatchesForLostItem(LostItem target, List<FoundItem> candidates, int limit);

    List<LostMatchResult> findMatchesForFoundItem(FoundItem target, List<LostItem> candidates, int limit);

    double cosineSimilarity(double[] a, double[] b);

    record FoundMatchResult(FoundItem item, double cosineSimilarity, Double imageSimilarity, double totalScore) {
        public FoundMatchResult(FoundItem item, double cosineSimilarity, double totalScore) {
            this(item, cosineSimilarity, null, totalScore);
        }
    }

    record LostMatchResult(LostItem item, double cosineSimilarity, Double imageSimilarity, double totalScore) {
        public LostMatchResult(LostItem item, double cosineSimilarity, double totalScore) {
            this(item, cosineSimilarity, null, totalScore);
        }
    }
}
