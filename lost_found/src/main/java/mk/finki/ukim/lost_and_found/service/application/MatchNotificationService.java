package mk.finki.ukim.lost_and_found.service.application;

import java.util.List;

public interface MatchNotificationService {

    /** Notifies about found items that match the given lost item at or above the threshold. */
    void notifyMatchesForLostItem(String lostItemId);

    /** Notifies about lost items that match the given found item at or above the threshold. */
    void notifyMatchesForFoundItem(String foundItemId);

    /** Ids of all lost items that are still open (used by the scheduled sweep). */
    List<String> findOpenLostItemIds();
}