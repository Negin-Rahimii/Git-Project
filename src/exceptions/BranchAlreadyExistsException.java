package exceptions;

public class BranchAlreadyExistsException extends VcsException {
    public BranchAlreadyExistsException(String name) {
        super("Branch already exists: " + name);
    }
}