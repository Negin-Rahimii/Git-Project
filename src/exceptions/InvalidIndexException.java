package exceptions;

public class InvalidIndexException extends VcsException {
    public InvalidIndexException(int index, int size) {
        super("Invalid index: " + index + " (size: " + size + ")");
    }
}