package exceptions;

public class EmptyStructureException extends VcsException {
    public EmptyStructureException(String structureName) {
        super(structureName + " is empty");
    }
}
