package core;

public class StagingEntry {
    private final String path;
    private final ChangeType type;
    private final String hash;
    public StagingEntry(String path, ChangeType type, String hash) {
        this.path = path;
        this.type = type;
        this.hash = hash;
    }

    public String getPath() {
        return path;
    }

    public ChangeType getType() {
        return type;
    }

    public String getHash() {
        return hash;
    }
}