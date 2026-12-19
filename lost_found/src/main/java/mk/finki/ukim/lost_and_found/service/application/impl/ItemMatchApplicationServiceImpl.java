package mk.finki.ukim.lost_and_found.service.application.impl;

import java.util.List;
import lombok.AllArgsConstructor;
import mk.finki.ukim.lost_and_found.model.domain.FoundItem;
import mk.finki.ukim.lost_and_found.model.domain.LostItem;
import mk.finki.ukim.lost_and_found.model.domain.User;
import mk.finki.ukim.lost_and_found.model.dto.FoundItemMatchResponseDto;
import mk.finki.ukim.lost_and_found.model.dto.LostItemMatchResponseDto;
import mk.finki.ukim.lost_and_found.model.enums.ItemStatus;
import mk.finki.ukim.lost_and_found.model.exceptions.FoundItemNotFoundException;
import mk.finki.ukim.lost_and_found.model.exceptions.LostItemNotFoundException;
import mk.finki.ukim.lost_and_found.repository.FoundItemRepository;
import mk.finki.ukim.lost_and_found.repository.LostItemRepository;
import mk.finki.ukim.lost_and_found.service.application.ItemMatchApplicationService;
import mk.finki.ukim.lost_and_found.service.domain.ItemMatchingService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@AllArgsConstructor
public class ItemMatchApplicationServiceImpl implements ItemMatchApplicationService {
    private final LostItemRepository lostItemRepository;
    private final FoundItemRepository foundItemRepository;
    private final ItemMatchingService itemMatchingService;

    @Override
    @Transactional(readOnly = true)
    public List<FoundItemMatchResponseDto> findFoundMatchesForLostItem(String lostItemId, User currentUser, int limit) {
        LostItem target = lostItemRepository.findById(lostItemId)
                .orElseThrow(() -> new LostItemNotFoundException(lostItemId));

        // Skip found items the current user posted or currently holds
        List<FoundItem> candidates = foundItemRepository
                .findAllByStatusAndPoster_IdNotAndHolder_IdNot(
                        ItemStatus.UNRESOLVED, currentUser.getId(), currentUser.getId());

        return itemMatchingService.findMatchesForLostItem(target, candidates, limit)
                .stream()
                .map(FoundItemMatchResponseDto::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<LostItemMatchResponseDto> findLostMatchesForFoundItem(String foundItemId, User currentUser, int limit) {
        FoundItem target = foundItemRepository.findById(foundItemId)
                .orElseThrow(() -> new FoundItemNotFoundException(foundItemId));

        // Skip lost items the current user posted
        List<LostItem> candidates = lostItemRepository
                .findAllByStatusAndPoster_IdNot(ItemStatus.UNRESOLVED, currentUser.getId());

        return itemMatchingService.findMatchesForFoundItem(target, candidates, limit)
                .stream()
                .map(LostItemMatchResponseDto::from)
                .toList();
    }
}