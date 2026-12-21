package exceptions;

public class RepositoryAlreadyExistsException extends VcsException {
    public RepositoryAlreadyExistsException() {
        super("Repository already exists in this folder");
    }
}