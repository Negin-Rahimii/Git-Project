package exceptions;

public class DetachedHeadException extends VcsException {
    public DetachedHeadException(String action) {
        super("Cannot run '" + action + "' in detached HEAD state");
    }
}
