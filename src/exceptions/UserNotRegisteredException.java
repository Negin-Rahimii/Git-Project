package exceptions;

public class UserNotRegisteredException extends VcsException {
    public UserNotRegisteredException() {
        super("No author registered. Run 'git register <name> <email>' first");
    }
}