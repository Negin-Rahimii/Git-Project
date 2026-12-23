package exceptions;

public class RemoteException extends VcsException {
    public RemoteException(String message) {
        super(message);
    }
}