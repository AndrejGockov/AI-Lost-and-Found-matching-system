package mk.finki.ukim.lost_and_found.jobs;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import mk.finki.ukim.lost_and_found.service.application.MatchNotificationService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@AllArgsConstructor
public class MatchNotificationScheduler {
    private final MatchNotificationService matchNotificationService;

    @Scheduled(cron = "${matching.notification.cron:0 */15 * * * *}")
    public void sweep() {
        // One item per transaction, so a single failure doesn't discard the whole run
        for (String lostItemId : matchNotificationService.findOpenLostItemIds()) {
            try {
                matchNotificationService.notifyMatchesForLostItem(lostItemId);
            } catch (RuntimeException e) {
                log.warn("Match sweep failed for lost item {}", lostItemId, e);
            }
        }
    }
}