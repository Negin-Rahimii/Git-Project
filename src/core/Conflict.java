package core;

public class Conflict {
    private final String path;
    private final String baseHash;
    private final String oursHash;
    private final String theirsHash;
    private boolean resolved;
    public Conflict(String path, String baseHash, String oursHash, String theirsHash) {
        this.path = path;
        this.baseHash = baseHash;
        this.oursHash = oursHash;
        this.theirsHash = theirsHash;
        this.resolved = false;
    }

    public String getPath() {
        return path;
    }

    public String getBaseHash() {
        return baseHash;
    }

    public String getOursHash() {
        return oursHash;
    }

    public String getTheirsHash() {
        return theirsHash;
    }

    public boolean isOursDeleted() {
        return oursHash == null;
    }

    public boolean isTheirsDeleted() {
        return theirsHash == null;
    }

    public boolean isResolved() {
        return resolved;
    }

    public void markResolved() {
        this.resolved = true;
    }
}