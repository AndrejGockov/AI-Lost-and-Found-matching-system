package mk.finki.ukim.lost_and_found.service.domain.impl;

import lombok.AllArgsConstructor;
import mk.finki.ukim.lost_and_found.model.domain.LostItem;
import mk.finki.ukim.lost_and_found.model.domain.LostItemImage;
import mk.finki.ukim.lost_and_found.model.domain.User;
import mk.finki.ukim.lost_and_found.model.enums.ItemStatus;
import mk.finki.ukim.lost_and_found.model.exceptions.FileTypeNotSupportedException;
import mk.finki.ukim.lost_and_found.model.exceptions.ImageLimitException;
import mk.finki.ukim.lost_and_found.model.exceptions.ImageSizeExceedsLimitException;
import mk.finki.ukim.lost_and_found.model.exceptions.LostItemNotFoundException;
import mk.finki.ukim.lost_and_found.repository.LostItemRepository;
import mk.finki.ukim.lost_and_found.service.domain.LostItemService;
import mk.finki.ukim.lost_and_found.service.domain.NotificationService;
import mk.finki.ukim.lost_and_found.util.ImageTypeDetector;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static mk.finki.ukim.lost_and_found.service.specifications.FieldFilterSpecification.*;

@Service
@AllArgsConstructor
public class LostItemServiceImpl implements LostItemService {
    private static final int MAX_IMAGES = 9;
    private static final int MAX_IMAGE_BYTES = 5 * 1024 * 1024; // 25 MB

    private final LostItemRepository lostItemRepository;
    private final NotificationService notificationService;

    @Override
    public List<LostItem> findAll(ItemStatus status) {
        return status == null
                ? lostItemRepository.findAll()
                : lostItemRepository.findAllByStatus(status);
    }

    @Override
    public List<LostItem> findAllWithEmptyEmbeddingsAndStatus(ItemStatus status) {
        return lostItemRepository.findAllByEmbeddingIsNullAndStatus(status);
    }

    @Override
    public List<LostItem> findAllByUser(User user) {
        return lostItemRepository.findAllByPoster(user);
    }

    @Override
    public Optional<LostItem> findById(String id) {
        return lostItemRepository.findById(id);
    }

    @Override
    public LostItem create(LostItem lostItem) {
        validateImages(lostItem.getImages());
        return lostItemRepository.save(lostItem);
    }

    @Override
    public LostItem update(String id, LostItem lostItem) {
        LostItem existing = lostItemRepository.findById(id)
                .orElseThrow(() -> new LostItemNotFoundException(id));

        existing.setTitle(lostItem.getTitle());
        existing.setDescription(lostItem.getDescription());
        existing.setDateLost(lostItem.getDateLost());
        existing.setLocationLost(lostItem.getLocationLost());

        // Sets flag to true and nullifies old embeddings
        existing.setUpdated(true);
        existing.setEmbedding(null);

        List<LostItemImage> newImages = lostItem.getImages();
        validateImages(newImages);

        // 1. Remove images checked for deletion using their String IDs
        if (lostItem.getDeleteImageIds() != null && !lostItem.getDeleteImageIds().isEmpty()) {
            existing.getImages().removeIf(img -> lostItem.getDeleteImageIds().contains(img.getId()));
        }

        // 2. Append newly uploaded images to the existing collection
        if (newImages != null && !newImages.isEmpty()) {
            for (LostItemImage image : newImages) {
                image.setItem(existing);
                existing.getImages().add(image);
            }
        }

        if (existing.getImages().size() > MAX_IMAGES) {
            throw new ImageLimitException(MAX_IMAGES);
//            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
//                    "At most " + MAX_IMAGES + " images are allowed per item");
        }

        return lostItemRepository.save(existing);
    }

    @Override
    public LostItem updateStatus(String id, ItemStatus itemStatus) {
        LostItem existing = lostItemRepository.findById(id)
                .orElseThrow(() -> new LostItemNotFoundException(id));
        existing.setStatus(itemStatus);
        lostItemRepository.save(existing);

        // Notify user of status update
        notificationService.updatedLostItemStatusNotification(existing.getPoster(), existing);
        return existing;
    }

    @Override
    public Optional<LostItem> deleteById(String id) {
        Optional<LostItem> lostItem = findById(id);
        lostItem.ifPresent(lostItemRepository::delete);
        return lostItem;
    }

    // Students filtering
    @Override
    public Page<LostItem> findPage(String title, int pageNum, int pageSize) {
        Specification<LostItem> specification = Specification.allOf(
                filterEqualsV(LostItem.class, "status", ItemStatus.UNRESOLVED),
                filterContainsText(LostItem.class, "title", title)
        );

        return lostItemRepository.findAll(specification, PageRequest.of(pageNum, pageSize, Sort.by(Sort.Direction.DESC, "datePosted")));
    }

    // Employees filtering
    @Override
    public Page<LostItem> findPage(String title, String posterName, ItemStatus status, int pageNum, int pageSize) {
        Specification<LostItem> specification = Specification.allOf(
                filterEqualsV(LostItem.class, "status", status),
                filterContainsText(LostItem.class, "title", title),
                filterContainsText(LostItem.class, "poster.name", posterName)
        );

        return lostItemRepository.findAll(specification, PageRequest.of(pageNum, pageSize, Sort.by(Sort.Direction.DESC, "datePosted")));
    }

    private void validateImages(List<LostItemImage> images) {
        if (images == null || images.isEmpty()) {
            return;
        }
        if (images.size() > MAX_IMAGES) {
            throw new ImageLimitException(MAX_IMAGES);
//            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
//                    "At most " + MAX_IMAGES + " images are allowed");
        }
        for (LostItemImage image : images) {
            byte[] bytes = image.getImgBytes();
            if (bytes.length > MAX_IMAGE_BYTES) {
                throw new ImageSizeExceedsLimitException(MAX_IMAGE_BYTES / (1024 * 1024));
//                throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE,
//                        "Image exceeds " + (MAX_IMAGE_BYTES / (1024 * 1024)) + " MB");
            }
            if (ImageTypeDetector.detect(bytes) == null) {
                throw new FileTypeNotSupportedException();
//                throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE,
//                        "Only photos are allowed as images (JPEG, PNG, GIF or WebP)");
            }
        }
    }

    @Override
    @Transactional
    public void updateEmbedding(String id, double[] embedding) {
        lostItemRepository.updateEmbedding(id, embedding);
    }
}