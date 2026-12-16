package mk.finki.ukim.lost_and_found.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PastOrPresent;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import mk.finki.ukim.lost_and_found.model.domain.FoundItem;
import mk.finki.ukim.lost_and_found.model.domain.FoundItemImage;
import mk.finki.ukim.lost_and_found.model.domain.User;
import mk.finki.ukim.lost_and_found.model.exceptions.CouldNotReadImageException;
import org.springframework.web.multipart.MultipartFile;

public record CreateOrUpdateFoundItemRequestDto(
        @NotBlank
        String holderId,
        @NotBlank
        String title,
        @NotBlank
        String description,
        @PastOrPresent
        LocalDate dateFound,
        String locationFound,
        boolean identifiable,
        List<MultipartFile> images,
        List<String> deleteImageIds
) {
    public FoundItem toFoundItem(User poster, User holder) {
        FoundItem item = new FoundItem();

        item.setPoster(poster);
        item.setHolder(holder);
        item.setTitle(title);
        item.setDescription(description);
        item.setDateFound(dateFound != null
                ? dateFound.atStartOfDay(ZoneId.systemDefault()).toInstant()
                : null);
        item.setLocationFound(locationFound);
        item.setIdentifiable(identifiable);
        item.setDeleteImageIds(deleteImageIds != null ? deleteImageIds : new ArrayList<>());

        if (images != null) {
            images.stream()
                    .filter(file -> file != null && !file.isEmpty())
                    .map(file -> toImage(file, item))
                    .forEach(item.getImages()::add);
        }
        return item;
    }

    private static FoundItemImage toImage(MultipartFile file, FoundItem item) {
        try {
            FoundItemImage image = new FoundItemImage();
            image.setItem(item);
            image.setImgBytes(file.getBytes());
            image.setSizeBytes((int) file.getSize());
            return image;
        } catch (Exception e) {
            throw new CouldNotReadImageException();
        }
    }
}