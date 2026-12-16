package mk.finki.ukim.lost_and_found.model.exceptions;

public class ImageLimitException extends RuntimeException {
    public ImageLimitException(int limit) {
        super("At most " + limit + " images are allowed");
    }
}
