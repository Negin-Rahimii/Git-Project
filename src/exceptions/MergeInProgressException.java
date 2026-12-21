package exceptions;

public class MergeInProgressException extends VcsException {
    public MergeInProgressException() {
        super("A merge is in progress. Resolve the conflicts or run 'git merge --abort' first");
    }
}