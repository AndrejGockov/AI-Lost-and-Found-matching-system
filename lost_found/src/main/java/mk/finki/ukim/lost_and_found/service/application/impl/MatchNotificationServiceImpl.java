package mk.finki.ukim.lost_and_found.service.application.impl;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import mk.finki.ukim.lost_and_found.model.domain.FoundItem;
import mk.finki.ukim.lost_and_found.model.domain.ItemMatchNotification;
import mk.finki.ukim.lost_and_found.model.domain.LostItem;
import mk.finki.ukim.lost_and_found.model.domain.Notification;
import mk.finki.ukim.lost_and_found.model.domain.User;
import mk.finki.ukim.lost_and_found.model.enums.ItemStatus;
import mk.finki.ukim.lost_and_found.repository.FoundItemRepository;
import mk.finki.ukim.lost_and_found.repository.ItemMatchNotificationRepository;
import mk.finki.ukim.lost_and_found.repository.LostItemRepository;
import mk.finki.ukim.lost_and_found.repository.NotificationRepository;
import mk.finki.ukim.lost_and_found.service.application.MatchNotificationService;
import mk.finki.ukim.lost_and_found.service.domain.ItemMatchingService;
import mk.finki.ukim.lost_and_found.service.domain.ItemMatchingService.FoundMatchResult;
import mk.finki.ukim.lost_and_found.service.domain.ItemMatchingService.LostMatchResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class MatchNotificationServiceImpl implements MatchNotificationService {

    private final LostItemRepository lostItemRepository;
    private final FoundItemRepository foundItemRepository;
    private final NotificationRepository notificationRepository;
    private final ItemMatchNotificationRepository itemMatchNotificationRepository;
    private final ItemMatchingService itemMatchingService;
    private final double threshold;

    public MatchNotificationServiceImpl(LostItemRepository lostItemRepository,
                                        FoundItemRepository foundItemRepository,
                                        NotificationRepository notificationRepository,
                                        ItemMatchNotificationRepository itemMatchNotificationRepository,
                                        ItemMatchingService itemMatchingService,
                                        @Value("${matching.notification.threshold:0.80}") double threshold) {
        this.lostItemRepository = lostItemRepository;
        this.foundItemRepository = foundItemRepository;
        this.notificationRepository = notificationRepository;
        this.itemMatchNotificationRepository = itemMatchNotificationRepository;
        this.itemMatchingService = itemMatchingService;
        this.threshold = threshold;
    }

    // REQUIRES_NEW: the event listener runs after the original transaction committed,
    // so a plain REQUIRED would join a finished transaction and never save anything
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void notifyMatchesForLostItem(String lostItemId) {
        LostItem lost = lostItemRepository.findById(lostItemId).orElse(null);
        if (lost == null || lost.getStatus() != ItemStatus.UNRESOLVED) {
            return;
        }

        String posterId = lost.getPoster().getId();
        List<FoundItem> candidates = foundItemRepository
                .findAllByStatusAndPoster_IdNotAndHolder_IdNot(ItemStatus.UNRESOLVED, posterId, posterId);

        for (FoundMatchResult match : itemMatchingService.findMatchesForLostItem(lost, candidates, Integer.MAX_VALUE)) {
            if (match.cosineSimilarity() >= threshold) {
                notifyPair(lost, match.item(), match.cosineSimilarity());
            }
        }
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void notifyMatchesForFoundItem(String foundItemId) {
        FoundItem found = foundItemRepository.findById(foundItemId).orElse(null);
        if (found == null || found.getStatus() != ItemStatus.UNRESOLVED) {
            return;
        }

        List<String> excluded = List.of(found.getPoster().getId(), found.getHolder().getId());
        List<LostItem> candidates = lostItemRepository
                .findAllByStatusAndPoster_IdNotIn(ItemStatus.UNRESOLVED, excluded);

        for (LostMatchResult match : itemMatchingService.findMatchesForFoundItem(found, candidates, Integer.MAX_VALUE)) {
            if (match.cosineSimilarity() >= threshold) {
                notifyPair(match.item(), found, match.cosineSimilarity());
            }
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> findOpenLostItemIds() {
        return lostItemRepository.findAllByStatus(ItemStatus.UNRESOLVED).stream()
                .map(LostItem::getId)
                .toList();
    }

    private void notifyPair(LostItem lost, FoundItem found, double similarity) {
        if (itemMatchNotificationRepository.existsByLostItemIdAndFoundItemId(lost.getId(), found.getId())) {
            return;
        }
        int percent = (int) Math.round(Math.min(1.0, similarity) * 100);

        // The person who lost the item
        send(lost.getPoster(),
                "A found item may match your lost item \"" + abbreviate(lost.getTitle()) + "\": \""
                        + abbreviate(found.getTitle()) + "\" (" + percent + "% match).",
                "/found-items/" + found.getId());

        // The person who found the item and whoever holds it now (often the same user)
        Map<String, User> finders = new LinkedHashMap<>();
        finders.put(found.getPoster().getId(), found.getPoster());
        finders.put(found.getHolder().getId(), found.getHolder());
        for (User finder : finders.values()) {
            send(finder,
                    "A lost item may match the found item \"" + abbreviate(found.getTitle()) + "\": \""
                            + abbreviate(lost.getTitle()) + "\" (" + percent + "% match).",
                    "/lost-items/" + lost.getId());
        }

        ItemMatchNotification record = new ItemMatchNotification();
        record.setLostItemId(lost.getId());
        record.setFoundItemId(found.getId());
        itemMatchNotificationRepository.save(record);

        log.info("Match notification sent: lost={} found={} similarity={}%", lost.getId(), found.getId(), percent);
    }

    private void send(User user, String message, String link) {
        Notification notification = new Notification();
        notification.setUser(user);
        notification.setMessage(message);
        notification.setLink(link);
        notificationRepository.save(notification);
    }

    private String abbreviate(String text) {
        if (text == null) {
            return "";
        }
        return text.length() <= 60 ? text : text.substring(0, 57) + "...";
    }
}