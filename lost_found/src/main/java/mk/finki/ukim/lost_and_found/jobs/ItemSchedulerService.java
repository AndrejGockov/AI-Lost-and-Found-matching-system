package mk.finki.ukim.lost_and_found.jobs;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import mk.finki.ukim.lost_and_found.model.domain.FoundItem;
import mk.finki.ukim.lost_and_found.model.domain.LostItem;
import mk.finki.ukim.lost_and_found.model.enums.ItemStatus;
import mk.finki.ukim.lost_and_found.service.domain.EmbeddingClientService;
import mk.finki.ukim.lost_and_found.service.domain.FoundItemService;
import mk.finki.ukim.lost_and_found.service.domain.GoogleTranslateService;
import mk.finki.ukim.lost_and_found.service.domain.LostItemService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ItemSchedulerService {

    private final LostItemService lostItemService;
    private final FoundItemService foundItemService;
    private final GoogleTranslateService googleTranslateService;
    private final EmbeddingClientService embeddingClientService;

    // For testing every 10 seconds, swap the annotation below:
     @Scheduled(cron = "*/20 * * * * *")
//    @Scheduled(cron = "0 */10 * * * *")
    public void itemEmbeddingsScheduler() {
        List<LostItem> unresolvedLostItems = lostItemService.findAllWithEmptyEmbeddingsAndStatus(ItemStatus.UNRESOLVED);
        List<FoundItem> unresolvedFoundItems = foundItemService.findAllWithEmptyEmbeddingsAndStatus(ItemStatus.UNRESOLVED);

        log.info("Embedding job started: {} lost, {} found unresolved items pending.",
                unresolvedLostItems.size(), unresolvedFoundItems.size());

        processLostItems(unresolvedLostItems);
        processFoundItems(unresolvedFoundItems);
    }

    private void processLostItems(List<LostItem> items) {
        if (items.isEmpty()) {
            return;
        }

        List<LostItem> readyItems = new ArrayList<>();
        List<String> translatedTexts = new ArrayList<>();

        for (LostItem item : items) {
            try {
                String text = buildAndTranslateText(item.getTitle(), item.getDescription(), item.getLocationLost());
                readyItems.add(item);
                translatedTexts.add(text);
            } catch (Exception e) {
                log.error("Translation failed for LostItem id={}: {}", item.getId(), e.getMessage());
            }
        }

        if (translatedTexts.isEmpty()) {
            return;
        }

        try {
            List<double[]> embeddings = embeddingClientService.generateEmbeddingsBatch(translatedTexts);
            for (int i = 0; i < readyItems.size(); i++) {
                lostItemService.updateEmbedding(readyItems.get(i).getId(), embeddings.get(i));
            }
        } catch (Exception e) {
            log.error("Batch embedding failed for {} lost items: {}", readyItems.size(), e.getMessage());
        }

    }

    private void processFoundItems(List<FoundItem> items) {
        if (items.isEmpty()) {
            return;
        }

        List<FoundItem> readyItems = new ArrayList<>();
        List<String> translatedTexts = new ArrayList<>();

        for (FoundItem item : items) {
            try {
                String text = buildAndTranslateText(item.getTitle(), item.getDescription(), item.getLocationFound());
                readyItems.add(item);
                translatedTexts.add(text);
            } catch (Exception e) {
                log.error("Translation failed for FoundItem id={}: {}", item.getId(), e.getMessage());
            }
        }

        if (translatedTexts.isEmpty()) {
            return;
        }

        try {
            List<double[]> embeddings = embeddingClientService.generateEmbeddingsBatch(translatedTexts);
            for (int i = 0; i < readyItems.size(); i++) {
                foundItemService.updateEmbedding(readyItems.get(i).getId(), embeddings.get(i));
            }
        } catch (Exception e) {
            log.error("Batch embedding failed for {} lost items: {}", readyItems.size(), e.getMessage());
        }

    }

    private String buildAndTranslateText(String title, String description, String location) {
        String combined = String.format("Title: %s. Description: %s. Location: %s.",
                nullToEmpty(title), nullToEmpty(description), nullToEmpty(location));
        return googleTranslateService.translateTextForEmbedding(combined);
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value.trim();
    }
}
