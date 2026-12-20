package exceptions;

public class VcsException extends RuntimeException {
    public VcsException(String message) {
        super(message);
    }
}