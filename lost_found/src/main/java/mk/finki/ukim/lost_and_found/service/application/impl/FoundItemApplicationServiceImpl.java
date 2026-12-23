package mk.finki.ukim.lost_and_found.service.application.impl;

import java.util.List;
import java.util.Optional;
import mk.finki.ukim.lost_and_found.model.domain.FoundItem;
import mk.finki.ukim.lost_and_found.model.domain.User;
import mk.finki.ukim.lost_and_found.model.dto.CreateOrUpdateFoundItemRequestDto;
import mk.finki.ukim.lost_and_found.model.dto.DisplayFoundItemResponseDto;
import mk.finki.ukim.lost_and_found.model.enums.ItemStatus;
import mk.finki.ukim.lost_and_found.model.events.FoundItemChangedEvent;
import mk.finki.ukim.lost_and_found.model.exceptions.CanOnlyModifyUnresolvedItemsException;
import mk.finki.ukim.lost_and_found.model.exceptions.FoundItemNotFoundException;
import mk.finki.ukim.lost_and_found.model.exceptions.OnlyHolderCanModifyPostException;
import mk.finki.ukim.lost_and_found.service.application.FoundItemApplicationService;
import mk.finki.ukim.lost_and_found.service.domain.FoundItemService;
import mk.finki.ukim.lost_and_found.service.domain.UserService;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import mk.finki.ukim.lost_and_found.service.application.ItemImageEmbeddingService;
import org.springframework.context.ApplicationEventPublisher;

@Service
public class FoundItemApplicationServiceImpl implements FoundItemApplicationService {

    private final UserService userService;
    private final FoundItemService foundItemService;
    private final ItemImageEmbeddingService itemImageEmbeddingService;
    private final ApplicationEventPublisher applicationEventPublisher;

    public FoundItemApplicationServiceImpl(UserService userService,
                                           FoundItemService foundItemService,
                                           ItemImageEmbeddingService itemImageEmbeddingService,
                                           ApplicationEventPublisher applicationEventPublisher) {
        this.userService = userService;
        this.foundItemService = foundItemService;
        this.itemImageEmbeddingService = itemImageEmbeddingService;
        this.applicationEventPublisher=applicationEventPublisher;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DisplayFoundItemResponseDto> findAllByUser(User user) {
        return DisplayFoundItemResponseDto.from(foundItemService.findAllByUser(user));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<DisplayFoundItemResponseDto> findById(String id) {
        return foundItemService
                .findById(id)
                .map(DisplayFoundItemResponseDto::from);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<DisplayFoundItemResponseDto> findByIdRestricted(String id) {
        return foundItemService
                .findById(id)
                .map(DisplayFoundItemResponseDto::fromRestricted);
    }

    @Override
    @Transactional
    public DisplayFoundItemResponseDto create(CreateOrUpdateFoundItemRequestDto requestDto, User poster) {
        User holder = userService.findByUsername(requestDto.holderId());
        FoundItem created = foundItemService.create(requestDto.toFoundItem(poster, holder));
        itemImageEmbeddingService.embedFoundImages(created.getImages());
        applicationEventPublisher.publishEvent(new FoundItemChangedEvent(created.getId()));
        return DisplayFoundItemResponseDto.from(created);
    }

    @Override
    @Transactional
    public DisplayFoundItemResponseDto update(String id, CreateOrUpdateFoundItemRequestDto requestDto, User user) {
        FoundItem existing = foundItemService
                .findById(id)
                .orElseThrow(() -> new FoundItemNotFoundException(id));

        if (!existing.getHolder().getId().equals(user.getId())) {
            throw new OnlyHolderCanModifyPostException();
        }

        // Only unresolved items can be edited
        if (!existing.getStatus().equals(ItemStatus.UNRESOLVED)) {
            throw new CanOnlyModifyUnresolvedItemsException();
        }

        User holder = userService.findByUsername(requestDto.holderId());
        FoundItem updated = foundItemService.update(
                id,
                requestDto.toFoundItem(existing.getPoster(), holder)
        );
        itemImageEmbeddingService.embedFoundImages(updated.getImages());

        applicationEventPublisher.publishEvent(new FoundItemChangedEvent(updated.getId()));
        return DisplayFoundItemResponseDto.from(updated);
    }

    @Override
    @Transactional
    public DisplayFoundItemResponseDto updateStatus(String id, ItemStatus itemStatus, User user) {
        FoundItem existing = foundItemService
                .findById(id)
                .orElseThrow(() -> new FoundItemNotFoundException(id));

        if (!existing.getHolder().getId().equals(user.getId())) {
            throw new OnlyHolderCanModifyPostException();
        }

        return DisplayFoundItemResponseDto.from(foundItemService.updateStatus(id, itemStatus));
    }

    @Override
    @Transactional
    public DisplayFoundItemResponseDto updateHolder(String id, String newHolderId, User user) {
        FoundItem existing = foundItemService
                .findById(id)
                .orElseThrow(() -> new FoundItemNotFoundException(id));

        if (!existing.getHolder().getId().equals(user.getId())) {
            throw new OnlyHolderCanModifyPostException();
        }

        return DisplayFoundItemResponseDto.from(foundItemService.updateHolder(id, newHolderId));
    }

    @Override
    @Transactional
    public Optional<DisplayFoundItemResponseDto> deleteById(String id, User user) {
        Optional<FoundItem> item = foundItemService.findById(id);

        item.ifPresent(i -> {
            if (!i.getHolder().getId().equals(user.getId())) {
                throw new OnlyHolderCanModifyPostException();
            }
        });

        Optional<DisplayFoundItemResponseDto> dto = item.map(DisplayFoundItemResponseDto::from);
        dto.ifPresent(d -> foundItemService.deleteById(id));

        return dto;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<DisplayFoundItemResponseDto> findPage(String title, String posterName, ItemStatus status, Boolean identifiable, User user, int pageNum, int pageSize) {
        if (userService.isStudent(user)) {
            return foundItemService
                    .findPage(title, identifiable, pageNum, pageSize)
                    .map(item -> item.isIdentifiable()
                            ? DisplayFoundItemResponseDto.from(item)
                            : DisplayFoundItemResponseDto.fromRestricted(item));
        }

        return foundItemService
                .findPage(title, posterName, status, identifiable, pageNum, pageSize)
                .map(item -> item.isIdentifiable()
                        ? DisplayFoundItemResponseDto.from(item)
                        : DisplayFoundItemResponseDto.fromRestricted(item));
    }
}