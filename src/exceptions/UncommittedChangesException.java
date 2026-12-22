package exceptions;

public class UncommittedChangesException extends VcsException {
    public UncommittedChangesException() {
        super("Working area or staging area has uncommitted changes. Commit or restore them first");
    }
}