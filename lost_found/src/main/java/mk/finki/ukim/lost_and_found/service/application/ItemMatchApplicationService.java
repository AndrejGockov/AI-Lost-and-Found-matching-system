package mk.finki.ukim.lost_and_found.service.application;

import java.util.List;
import mk.finki.ukim.lost_and_found.model.domain.User;
import mk.finki.ukim.lost_and_found.model.dto.FoundItemMatchResponseDto;
import mk.finki.ukim.lost_and_found.model.dto.LostItemMatchResponseDto;

public interface ItemMatchApplicationService {

    /** Found items that may match the lost item; excludes found items the current user posted or holds. */
    List<FoundItemMatchResponseDto> findFoundMatchesForLostItem(String lostItemId, User currentUser, int limit);

    /** Lost items that may match the found item; excludes lost items the current user posted. */
    List<LostItemMatchResponseDto> findLostMatchesForFoundItem(String foundItemId, User currentUser, int limit);
}