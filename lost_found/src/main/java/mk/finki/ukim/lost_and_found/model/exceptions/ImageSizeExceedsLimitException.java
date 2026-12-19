package mk.finki.ukim.lost_and_found.model.exceptions;

public class ImageSizeExceedsLimitException extends RuntimeException {
    public ImageSizeExceedsLimitException(int limit) {
        super("Image exceeds " + limit + " MB");
    }
}
