package exceptions;

public class CommitNotFoundException extends VcsException {
    public CommitNotFoundException(String id) {
        super("Commit not found: " + id);
    }
}