package mk.finki.ukim.lost_and_found.service.domain.impl;

import lombok.AllArgsConstructor;
import mk.finki.ukim.lost_and_found.model.domain.FoundItem;
import mk.finki.ukim.lost_and_found.model.domain.FoundItemImage;
import mk.finki.ukim.lost_and_found.model.domain.User;
import mk.finki.ukim.lost_and_found.model.enums.ItemStatus;
import mk.finki.ukim.lost_and_found.model.exceptions.FileTypeNotSupportedException;
import mk.finki.ukim.lost_and_found.model.exceptions.FoundItemNotFoundException;
import mk.finki.ukim.lost_and_found.model.exceptions.ImageLimitException;
import mk.finki.ukim.lost_and_found.model.exceptions.ImageSizeExceedsLimitException;
import mk.finki.ukim.lost_and_found.repository.FoundItemRepository;
import mk.finki.ukim.lost_and_found.service.domain.FoundItemService;
import mk.finki.ukim.lost_and_found.service.domain.NotificationService;
import mk.finki.ukim.lost_and_found.service.domain.UserService;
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

import static mk.finki.ukim.lost_and_found.service.specifications.FieldFilterSpecification.filterContainsText;
import static mk.finki.ukim.lost_and_found.service.specifications.FieldFilterSpecification.filterEqualsV;

@Service
@AllArgsConstructor
public class FoundItemServiceImpl implements FoundItemService {
    private static final int MAX_IMAGES = 9;
    private static final int MAX_IMAGE_BYTES = 5 * 1024 * 1024; // 25 MB

    private final FoundItemRepository foundItemRepository;
    private final UserService userService;
    private final NotificationService notificationService;

    @Override
    public List<FoundItem> findAll(ItemStatus status) {
        if (status == null) {
            return foundItemRepository.findAll();
        }
        return foundItemRepository.findAllByStatus(status);
    }

    @Override
    public List<FoundItem> findAllWithEmptyEmbeddingsAndStatus(ItemStatus status) {
        return foundItemRepository.findAllByEmbeddingIsNullAndStatus(status);
    }

    // Refers to the current holder, not poster
    @Override
    public List<FoundItem> findAllByUser(User user) {
        return foundItemRepository.findAllByHolder(user);
    }

    @Override
    public Optional<FoundItem> findById(String id) {
        return foundItemRepository.findById(id);
    }

    @Override
    public FoundItem create(FoundItem foundItem) {
        validateImages(foundItem.getImages());
        return foundItemRepository.save(foundItem);
    }

    @Override
    public FoundItem update(String id, FoundItem foundItem) {
        FoundItem existing = foundItemRepository.findById(id)
                .orElseThrow(() -> new FoundItemNotFoundException(id));

        existing.setTitle(foundItem.getTitle());
        existing.setDescription(foundItem.getDescription());
        existing.setDateFound(foundItem.getDateFound());
        existing.setLocationFound(foundItem.getLocationFound());
        existing.setIdentifiable(foundItem.isIdentifiable());

        // Sets flag to true and nullifies old embeddings
        existing.setUpdated(true);
        existing.setEmbedding(null);

        List<FoundItemImage> newImages = foundItem.getImages();
        validateImages(newImages);

        // 1. Remove only the images checked for deletion
        if (foundItem.getDeleteImageIds() != null && !foundItem.getDeleteImageIds().isEmpty()) {
            existing.getImages().removeIf(img -> foundItem.getDeleteImageIds().contains(img.getId()));
        }

        // 2. Append newly uploaded images to the existing collection
        if (newImages != null && !newImages.isEmpty()) {
            for (FoundItemImage image : newImages) {
                image.setItem(existing);
                existing.getImages().add(image);
            }
        }

        if (existing.getImages().size() > MAX_IMAGES) {
            throw new ImageLimitException(MAX_IMAGES);
//            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
//                    "At most " + MAX_IMAGES + " images are allowed per item");
        }

        return foundItemRepository.save(existing);
    }

    @Override
    public FoundItem updateStatus(String id, ItemStatus itemStatus) {
        FoundItem existing = foundItemRepository.findById(id)
                .orElseThrow(() -> new FoundItemNotFoundException(id));
        existing.setStatus(itemStatus);
        foundItemRepository.save(existing);

        // Notify user of status update
        notificationService.updatedFoundItemStatusNotification(existing.getPoster(), existing);
        return existing;
    }

    @Override
    public FoundItem updateHolder(String foundItemId, String newHolderId) {
        FoundItem existing = foundItemRepository.findById(foundItemId)
                .orElseThrow(() -> new FoundItemNotFoundException(foundItemId));

        User newHolder = userService.findByUsername(newHolderId);
        existing.setHolder(newHolder);

        return foundItemRepository.save(existing);
    }

    @Override
    public Optional<FoundItem> deleteById(String id) {
        Optional<FoundItem> existing = foundItemRepository.findById(id);
        existing.ifPresent(item -> foundItemRepository.deleteById(id));
        return existing;
    }

    // Students filtering
    @Override
    public Page<FoundItem> findPage(String title, Boolean identifiable, int pageNum, int pageSize) {
        Specification<FoundItem> specification = Specification.allOf(
                filterEqualsV(FoundItem.class, "status", ItemStatus.UNRESOLVED),
                filterEqualsV(FoundItem.class, "identifiable", identifiable),
                filterContainsText(FoundItem.class, "title", title)
        );

        return foundItemRepository.findAll(specification, PageRequest.of(pageNum, pageSize, Sort.by(Sort.Direction.DESC, "lastUpdated")));
    }

    // Employees filtering
    @Override
    public Page<FoundItem> findPage(String title, String posterName, ItemStatus status, Boolean identifiable, int pageNum, int pageSize) {
        Specification<FoundItem> specification = Specification.allOf(
                filterEqualsV(FoundItem.class, "status", status),
                filterEqualsV(FoundItem.class, "identifiable", identifiable),
                filterContainsText(FoundItem.class, "title", title),
                filterContainsText(FoundItem.class, "poster.name", posterName)
        );

        return foundItemRepository.findAll(specification, PageRequest.of(pageNum, pageSize, Sort.by(Sort.Direction.DESC, "lastUpdated")));
    }

    private void validateImages(List<FoundItemImage> images) {
        if (images == null || images.isEmpty()) {
            return;
        }
        if (images.size() > MAX_IMAGES) {
            throw new ImageLimitException(MAX_IMAGES);
//            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
//                    "At most " + MAX_IMAGES + " images are allowed");
        }
        for (FoundItemImage image : images) {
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
        foundItemRepository.updateEmbedding(id, embedding);
    }
}