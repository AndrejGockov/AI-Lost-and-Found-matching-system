package mk.finki.ukim.lost_and_found.model.dto;

import mk.finki.ukim.lost_and_found.service.domain.ItemMatchingService.FoundMatchResult;

public record FoundItemMatchResponseDto(
        DisplayFoundItemResponseDto item,
        int similarityPercent
) {
    public static FoundItemMatchResponseDto from(FoundMatchResult result) {
        // Non-identifiable items only expose the restricted view
        DisplayFoundItemResponseDto dto = result.item().isIdentifiable()
                ? DisplayFoundItemResponseDto.from(result.item())
                : DisplayFoundItemResponseDto.fromRestricted(result.item());

        double clamped = Math.max(0, Math.min(1, result.cosineSimilarity()));
        return new FoundItemMatchResponseDto(dto, (int) Math.round(clamped * 100));
    }
}