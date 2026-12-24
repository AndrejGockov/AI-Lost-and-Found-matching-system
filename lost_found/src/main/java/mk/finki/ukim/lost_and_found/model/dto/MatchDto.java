package mk.finki.ukim.lost_and_found.model.dto;

public record MatchDto(
        String id,
        String title,
        String location,
        double cosineSimilarity,
        double totalScore
) {}