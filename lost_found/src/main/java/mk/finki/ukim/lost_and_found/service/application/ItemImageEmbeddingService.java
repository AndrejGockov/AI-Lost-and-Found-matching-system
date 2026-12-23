package mk.finki.ukim.lost_and_found.service.application;

import java.util.List;
import mk.finki.ukim.lost_and_found.model.domain.FoundItemImage;
import mk.finki.ukim.lost_and_found.model.domain.LostItemImage;

public interface ItemImageEmbeddingService {

    /** Fills in the embedding of every image that has none. Never throws: failures leave it null. */
    void embedLostImages(List<LostItemImage> images);

    void embedFoundImages(List<FoundItemImage> images);

    /** Embeds all unresolved items' images that have no embedding yet. Returns how many were updated. */
    int backfillMissingEmbeddings();
}