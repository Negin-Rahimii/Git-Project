package exceptions;

public class NoMergeInProgressException extends VcsException {
    public NoMergeInProgressException() {
        super("No merge is in progress");
    }
}