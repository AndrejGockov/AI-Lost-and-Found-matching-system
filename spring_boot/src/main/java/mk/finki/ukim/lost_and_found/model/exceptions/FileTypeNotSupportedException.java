package mk.finki.ukim.lost_and_found.model.exceptions;

public class FileTypeNotSupportedException extends RuntimeException {
    public FileTypeNotSupportedException() {
        super("File type is not supported");
    }
}
