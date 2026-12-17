package mk.finki.ukim.lost_and_found.web;

import lombok.RequiredArgsConstructor;
import mk.finki.ukim.lost_and_found.model.domain.FoundItem;
import mk.finki.ukim.lost_and_found.model.domain.LostItem;
import mk.finki.ukim.lost_and_found.model.enums.ItemStatus;
import mk.finki.ukim.lost_and_found.service.domain.FoundItemService;
import mk.finki.ukim.lost_and_found.service.domain.ItemMatchingService;
import mk.finki.ukim.lost_and_found.service.domain.LostItemService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/dev/matching")
@RequiredArgsConstructor
public class MatchingDebugController {

    private final LostItemService lostItemService;
    private final FoundItemService foundItemService;
    private final ItemMatchingService itemMatchingService;

    public record MatchDebugDto(
            String id,
            String title,
            String location,
            double cosineSimilarity,
            double totalScore
    ) {}

    @GetMapping("/lost/{lostItemId}")
    public List<MatchDebugDto> matchesForLost(
            @PathVariable String lostItemId,
            @RequestParam(defaultValue = "5") int limit
    ) {
        LostItem target = lostItemService.findById(lostItemId)
                .orElseThrow(() -> new IllegalArgumentException("LostItem not found: " + lostItemId));

        List<FoundItem> candidates = foundItemService.findAll(ItemStatus.UNRESOLVED);

        return itemMatchingService.findMatchesForLostItem(target, candidates, limit).stream()
                .map(m -> new MatchDebugDto(
                        m.item().getId(),
                        m.item().getTitle(),
                        m.item().getLocationFound(),
                        m.cosineSimilarity(),
                        m.totalScore()
                ))
                .toList();
    }

    @GetMapping("/found/{foundItemId}")
    public List<MatchDebugDto> matchesForFound(
            @PathVariable String foundItemId,
            @RequestParam(defaultValue = "5") int limit
    ) {
        FoundItem target = foundItemService.findById(foundItemId)
                .orElseThrow(() -> new IllegalArgumentException("FoundItem not found: " + foundItemId));

        List<LostItem> candidates = lostItemService.findAll(ItemStatus.UNRESOLVED);

        return itemMatchingService.findMatchesForFoundItem(target, candidates, limit).stream()
                .map(m -> new MatchDebugDto(
                        m.item().getId(),
                        m.item().getTitle(),
                        m.item().getLocationLost(),
                        m.cosineSimilarity(),
                        m.totalScore()
                ))
                .toList();
    }
}
