package core;

import datastructures.AVLTree;

public class Commit {
    private final String hash;
    private final String parentHash;
    private final String author;
    private final long timestamp;
    private final String message;
    private final AVLTree<String, TrackedFile> files;
    public Commit(String hash, String parentHash, String author, long timestamp, String message, AVLTree<String, TrackedFile> files) {
        this.hash = hash;
        this.parentHash = parentHash;
        this.author = author;
        this.timestamp = timestamp;
        this.message = message;
        this.files = files;
    }

    public String getHash() {
        return hash;
    }

    public String getParentHash() {
        return parentHash;
    }

    public boolean hasParent() {
        return parentHash != null && !parentHash.isEmpty();
    }

    public String getAuthor() {
        return author;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public String getMessage() {
        return message;
    }

    public AVLTree<String, TrackedFile> getFiles() {
        return files;
    }

    public String physicalCommitIdOf(String path) {
        TrackedFile file = files.get(path);
        if (file == null) {
            return null;
        }
        return file.isPointer() ? file.getSourceCommitId() : hash;
    }

    public String hashOf(String path) {
        TrackedFile file = files.get(path);
        return file == null ? null : file.getHash();
    }

    public static boolean sameHash(String a, String b) {
        return a == null ? b == null : a.equals(b);
    }
}