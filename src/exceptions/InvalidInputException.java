package exceptions;

public class InvalidInputException extends VcsException {
    public InvalidInputException(String message) {
        super(message);
    }
}