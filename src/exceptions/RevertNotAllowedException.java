package exceptions;

public class RevertNotAllowedException extends VcsException {
    public RevertNotAllowedException(String path) {
        super("Cannot revert: file '" + path + "' was changed again by a later commit");
    }
}