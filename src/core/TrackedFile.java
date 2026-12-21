package core;

public class TrackedFile {
    private final String path;
    private final String hash;
    private final String sourceCommitId;
    public TrackedFile(String path, String hash, String sourceCommitId) {
        this.path = path;
        this.hash = hash;
        this.sourceCommitId = sourceCommitId;
    }

    public static TrackedFile physical(String path, String hash) {
        return new TrackedFile(path, hash, null);
    }

    public static TrackedFile pointer(String path, String hash, String sourceCommitId) {
        return new TrackedFile(path, hash, sourceCommitId);
    }

    public String getPath() {
        return path;
    }

    public String getHash() {
        return hash;
    }

    public String getSourceCommitId() {
        return sourceCommitId;
    }

    public boolean isPointer() {
        return sourceCommitId != null;
    }
}