package mk.finki.ukim.lost_and_found.service.domain.impl;

import lombok.AllArgsConstructor;
import mk.finki.ukim.lost_and_found.model.domain.LostItem;
import mk.finki.ukim.lost_and_found.model.domain.LostItemImage;
import mk.finki.ukim.lost_and_found.model.domain.User;
import mk.finki.ukim.lost_and_found.model.enums.ItemStatus;
import mk.finki.ukim.lost_and_found.model.exceptions.LostItemNotFoundException;
import mk.finki.ukim.lost_and_found.repository.LostItemRepository;
import mk.finki.ukim.lost_and_found.service.domain.LostItemService;
import mk.finki.ukim.lost_and_found.service.domain.NotificationService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

import static mk.finki.ukim.lost_and_found.service.specifications.FieldFilterSpecification.*;

@Service
@AllArgsConstructor
public class LostItemServiceImpl implements LostItemService {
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

        // 1. Remove images checked for deletion using their String IDs[cite: 13]
        if (lostItem.getDeleteImageIds() != null && !lostItem.getDeleteImageIds().isEmpty()) {
            existing.getImages().removeIf(img -> lostItem.getDeleteImageIds().contains(img.getId()));
        }

        // 2. Append newly uploaded images to the existing collection
        List<LostItemImage> newImages = lostItem.getImages();
        if (newImages != null && !newImages.isEmpty()) {
            for (LostItemImage image : newImages) {
                image.setItem(existing);
                existing.getImages().add(image);
            }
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
}