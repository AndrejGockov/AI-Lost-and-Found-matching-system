package mk.finki.ukim.lost_and_found.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PastOrPresent;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import mk.finki.ukim.lost_and_found.model.domain.LostItem;
import mk.finki.ukim.lost_and_found.model.domain.LostItemImage;
import mk.finki.ukim.lost_and_found.model.domain.User;
import mk.finki.ukim.lost_and_found.model.exceptions.CouldNotReadImageException;
import org.springframework.web.multipart.MultipartFile;

public record CreateOrUpdateLostItemRequestDto(
        @NotBlank
        String title,
        @NotBlank
        String description,
        @PastOrPresent
        LocalDate dateLost,
        String locationLost,
        List<MultipartFile> images,
        List<String> deleteImageIds
) {

    public LostItem toLostItem(User poster) {
        LostItem item = new LostItem();

        item.setPoster(poster);
        item.setTitle(title);
        item.setDescription(description);
        item.setDateLost(dateLost != null
                ? dateLost.atStartOfDay(ZoneId.systemDefault()).toInstant()
                : null);
        item.setLocationLost(locationLost);
        item.setDeleteImageIds(deleteImageIds != null ? deleteImageIds : new ArrayList<>());

        if (images != null) {
            images.stream()
                    .filter(file -> file != null && !file.isEmpty())
                    .map(file -> toImage(file, item))
                    .forEach(item.getImages()::add);
        }
        return item;
    }

    private static LostItemImage toImage(MultipartFile file, LostItem item) {
        try {
            LostItemImage image = new LostItemImage();
            image.setItem(item);
            image.setImgBytes(file.getBytes());
            image.setSizeBytes((int) file.getSize());
            return image;
        } catch (Exception e) {
            throw new CouldNotReadImageException();
        }
    }
}