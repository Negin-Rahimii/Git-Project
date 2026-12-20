package exceptions;

public class BranchNotFoundException extends VcsException {
    public BranchNotFoundException(String name) {
        super("Branch not found: " + name);
    }
}