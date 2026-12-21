package exceptions;

public class PathNotFoundException extends VcsException {
    public PathNotFoundException(String path) {
        super("Path not found: " + path);
    }
}
