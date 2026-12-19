package mk.finki.ukim.lost_and_found.model.exceptions;

public class CanOnlyModifyUnresolvedItemsException extends RuntimeException {
    public CanOnlyModifyUnresolvedItemsException() {
        super("You are unable to edit this item.");
    }

    @Override
    public String getMessage() {
        return "You are unable to edit this item.";
    }
}
