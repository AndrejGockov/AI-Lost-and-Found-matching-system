package mk.finki.ukim.lost_and_found.model.dto;

import mk.finki.ukim.lost_and_found.service.domain.ItemMatchingService.LostMatchResult;

public record LostItemMatchResponseDto(
        DisplayLostItemResponseDto item,
        int similarityPercent
) {
    public static LostItemMatchResponseDto from(LostMatchResult result) {
        double clamped = Math.max(0, Math.min(1, result.cosineSimilarity()));
        return new LostItemMatchResponseDto(
                DisplayLostItemResponseDto.from(result.item()),
                (int) Math.round(clamped * 100));
    }
}