package exceptions;

public class RepositoryNotInitializedException extends VcsException {
    public RepositoryNotInitializedException() {
        super("Repository is not initialized. Run 'git init' first");
    }
}