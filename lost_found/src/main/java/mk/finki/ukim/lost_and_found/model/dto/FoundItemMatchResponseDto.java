package mk.finki.ukim.lost_and_found.model.dto;

import mk.finki.ukim.lost_and_found.service.domain.ItemMatchingService.FoundMatchResult;

public record FoundItemMatchResponseDto(
        DisplayFoundItemResponseDto item,
        int similarityPercent,
        Integer imageSimilarityPercent
) {
    public static FoundItemMatchResponseDto from(FoundMatchResult result) {
        // Non-identifiable items only expose the restricted view
        DisplayFoundItemResponseDto dto = result.item().isIdentifiable()
                ? DisplayFoundItemResponseDto.from(result.item())
                : DisplayFoundItemResponseDto.fromRestricted(result.item());

        return new FoundItemMatchResponseDto(
                dto,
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
