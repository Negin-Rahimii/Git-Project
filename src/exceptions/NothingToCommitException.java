package exceptions;

public class NothingToCommitException extends VcsException {
    public NothingToCommitException() {
        super("Nothing to commit: staging area is empty");
    }
}
