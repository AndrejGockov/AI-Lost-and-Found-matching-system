package mk.finki.ukim.lost_and_found.service.application;

import java.util.List;
import mk.finki.ukim.lost_and_found.model.domain.User;
import mk.finki.ukim.lost_and_found.model.dto.FoundItemMatchResponseDto;
import mk.finki.ukim.lost_and_found.model.dto.LostItemMatchResponseDto;

public interface ItemMatchApplicationService {

    /**
     * Found items that may correspond to the given lost item.
     * Excludes found items the current user posted or currently holds,
     * and only considers UNRESOLVED candidates.
     */
    List<FoundItemMatchResponseDto> findFoundMatchesForLostItem(String lostItemId, User currentUser, int limit);

    /**
     * Lost items that may correspond to the given found item.
     * Excludes lost items the current user posted,
     * and only considers UNRESOLVED candidates.
     */
    List<LostItemMatchResponseDto> findLostMatchesForFoundItem(String foundItemId, User currentUser, int limit);
}