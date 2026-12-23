package mk.finki.ukim.lost_and_found.service.application.impl;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import mk.finki.ukim.lost_and_found.model.domain.FoundItemImage;
import mk.finki.ukim.lost_and_found.model.domain.LostItemImage;
import mk.finki.ukim.lost_and_found.model.enums.ItemStatus;
import mk.finki.ukim.lost_and_found.repository.FoundItemImageRepository;
import mk.finki.ukim.lost_and_found.repository.LostItemImageRepository;
import mk.finki.ukim.lost_and_found.service.application.ItemImageEmbeddingService;
import mk.finki.ukim.lost_and_found.service.domain.EmbeddingClientService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@AllArgsConstructor
public class ItemImageEmbeddingServiceImpl implements ItemImageEmbeddingService {
    private static final int CHUNK_SIZE = 16;

    private final EmbeddingClientService embeddingClientService;
    private final LostItemImageRepository lostItemImageRepository;
    private final FoundItemImageRepository foundItemImageRepository;

    @Override
    public void embedLostImages(List<LostItemImage> images) {
        embed(images, LostItemImage::getImgBytes, LostItemImage::getEmbedding, LostItemImage::setEmbedding);
    }

    @Override
    public void embedFoundImages(List<FoundItemImage> images) {
        embed(images, FoundItemImage::getImgBytes, FoundItemImage::getEmbedding, FoundItemImage::setEmbedding);
    }

    @Override
    @Transactional
    public int backfillMissingEmbeddings() {
        int lost = backfill(
                lostItemImageRepository.findAllUnresolvedWithoutEmbedding(ItemStatus.UNRESOLVED),
                LostItemImage::getId, LostItemImage::getImgBytes, lostItemImageRepository::updateEmbedding);
        int found = backfill(
                foundItemImageRepository.findAllUnresolvedWithoutEmbedding(ItemStatus.UNRESOLVED),
                FoundItemImage::getId, FoundItemImage::getImgBytes, foundItemImageRepository::updateEmbedding);
        return lost + found;
    }

    /** Sets the embedding on managed entities; the enclosing transaction persists it. Never throws. */
    private <T> void embed(List<T> images,
                           Function<T, byte[]> bytes,
                           Function<T, double[]> getEmbedding,
                           BiConsumer<T, double[]> setEmbedding) {
        if (images == null) {
            return;
        }
        List<T> missing = images.stream().filter(i -> getEmbedding.apply(i) == null).toList();
        if (missing.isEmpty()) {
            return;
        }
        try {
            List<double[]> vectors = embeddingClientService.generateImageEmbeddingsBatch(
                    missing.stream().map(bytes).toList());
            for (int i = 0; i < missing.size(); i++) {
                setEmbedding.accept(missing.get(i), vectors.get(i));
            }
        } catch (RuntimeException e) {
            // Posting an item must not fail because the embedding service is down; the backfill catches these later
            log.warn("Image embedding failed for {} image(s)", missing.size(), e);
        }
    }

    private <T> int backfill(List<T> images,
                             Function<T, String> id,
                             Function<T, byte[]> bytes,
                             BiConsumer<String, double[]> updater) {
        int done = 0;
        for (int start = 0; start < images.size(); start += CHUNK_SIZE) {
            List<T> chunk = images.subList(start, Math.min(start + CHUNK_SIZE, images.size()));
            try {
                List<double[]> vectors = embeddingClientService.generateImageEmbeddingsBatch(
                        chunk.stream().map(bytes).toList());
                for (int i = 0; i < chunk.size(); i++) {
                    updater.accept(id.apply(chunk.get(i)), vectors.get(i));
                }
                done += chunk.size();
            } catch (RuntimeException e) {
                log.warn("Backfill failed for a chunk of {} image(s); skipping it", chunk.size(), e);
            }
        }
        return done;
    }
}