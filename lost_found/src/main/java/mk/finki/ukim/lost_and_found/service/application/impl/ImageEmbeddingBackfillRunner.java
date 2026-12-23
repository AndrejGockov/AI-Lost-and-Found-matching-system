package mk.finki.ukim.lost_and_found.service.application.impl;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import mk.finki.ukim.lost_and_found.service.application.ItemImageEmbeddingService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@AllArgsConstructor
@ConditionalOnProperty(name = "embedding.backfill.enabled", havingValue = "true")
public class ImageEmbeddingBackfillRunner implements ApplicationRunner {
    private final ItemImageEmbeddingService itemImageEmbeddingService;

    @Override
    public void run(ApplicationArguments args) {
        log.info("Image embedding backfill finished: {} image(s) updated",
                itemImageEmbeddingService.backfillMissingEmbeddings());
    }
}