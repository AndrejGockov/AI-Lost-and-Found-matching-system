package mk.finki.ukim.lost_and_found.model.dto;

import mk.finki.ukim.lost_and_found.service.domain.ItemMatchingService.LostMatchResult;

public record LostItemMatchResponseDto(
        DisplayLostItemResponseDto item,
        int similarityPercent,
        Integer imageSimilarityPercent
) {
    public static LostItemMatchResponseDto from(LostMatchResult result) {
        return new LostItemMatchResponseDto(
                DisplayLostItemResponseDto.from(result.item()),
                toPercent(result.cosineSimilarity()),
                toPercentOrNull(result.imageSimilarity()));
    }

    private static int toPercent(double value) {
        return (int) Math.round(Math.max(0, Math.min(1, value)) * 100);
    }

    private static Integer toPercentOrNull(Double value) {
        return value == null ? null : toPercent(value);
    }
}