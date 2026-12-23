package mk.finki.ukim.lost_and_found.service.application.impl;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import mk.finki.ukim.lost_and_found.model.events.FoundItemChangedEvent;
import mk.finki.ukim.lost_and_found.model.events.LostItemChangedEvent;
import mk.finki.ukim.lost_and_found.service.application.MatchNotificationService;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@AllArgsConstructor
public class MatchNotificationListener {
    private final MatchNotificationService matchNotificationService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onLostItemChanged(LostItemChangedEvent event) {
        try {
            matchNotificationService.notifyMatchesForLostItem(event.itemId());
        } catch (RuntimeException e) {
            // Never break posting an item because notifying failed; the scheduled sweep retries
            log.warn("Match notification failed for lost item {}", event.itemId(), e);
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onFoundItemChanged(FoundItemChangedEvent event) {
        try {
            matchNotificationService.notifyMatchesForFoundItem(event.itemId());
        } catch (RuntimeException e) {
            log.warn("Match notification failed for found item {}", event.itemId(), e);
        }
    }
}