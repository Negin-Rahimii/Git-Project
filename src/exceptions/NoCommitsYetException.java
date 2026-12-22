package exceptions;

public class NoCommitsYetException extends VcsException {
    public NoCommitsYetException() {
        super("No commits yet");
    }
}