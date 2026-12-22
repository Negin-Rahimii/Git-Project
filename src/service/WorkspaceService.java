package service;

import algorithms.Hasher;
import core.*;
import datastructures.*;
import exceptions.*;
import storage.RepositoryStore;

public class WorkspaceService {
    private static final String REPO_DIR = ".mygit";
    private final RepositoryContext context;
    private final Hasher hasher;
    public WorkspaceService(RepositoryContext context, Hasher hasher) {
        this.context = context;
        this.hasher = hasher;
    }

    public String add(String rawPath) {
        Repository repo = context.requireRepository();
        RepositoryStore store = context.getStore();
        String scope = normalize(rawPath);
        Commit head = repo.getHeadCommit();
        StagingArea staging = repo.getStagingArea();
        int changes = 0;
        boolean matched = scope.isEmpty();
        MyArrayList<String> workspace = store.listWorkspaceFiles();
        for (int i = 0; i < workspace.size(); i++) {
            String path = workspace.get(i);
            if (!inScope(path, scope)) {
                continue;
            }
            matched = true;
            byte[] content = store.readWorkspaceFile(path);
            String hash = hasher.hashBlob(content);
            TrackedFile committed = head == null ? null : head.getFiles().get(path);
            if (committed != null && committed.getHash().equals(hash)) {
                if (staging.contains(path)) {
                    unstage(store, staging, path);
                    changes++;
                }
                continue;
            }
            StagingEntry old = staging.get(path);
            if (old != null && old.getType() != ChangeType.DELETED && hash.equals(old.getHash())) {
                continue;
            }
            ChangeType type = committed == null ? ChangeType.ADDED : ChangeType.MODIFIED;
            store.writeStagingFile(path, content);
            staging.put(new StagingEntry(path, type, hash));
            changes++;
        }
        MyArrayList<String> tracked = trackedPaths(repo);
        for (int i = 0; i < tracked.size(); i++) {
            String path = tracked.get(i);
            if (!inScope(path, scope) || store.workspaceFileExists(path)) {
                continue;
            }
            matched = true;
            TrackedFile committed = head == null ? null : head.getFiles().get(path);
            StagingEntry entry = staging.get(path);
            if (committed != null) {
                if (entry == null || entry.getType() != ChangeType.DELETED) {
                    store.deleteStagingFile(path);
                    staging.put(new StagingEntry(path, ChangeType.DELETED, null));
                    changes++;
                }
            } else if (entry != null) {
                unstage(store, staging, path);
                changes++;
            }
        }
        if (!matched) {
            throw new PathNotFoundException(rawPath);
        }
        context.save();
        return changes == 0 ? "Nothing to stage" : "Staged " + changes + " change(s)";
    }

    public String status() {
        Repository repo = context.requireRepository();
        RepositoryStore store = context.getStore();
        Commit head = repo.getHeadCommit();
        AVLTree<String, String> reference = new AVLTree<>();
        if (head != null) {
            MyArrayList<TrackedFile> committed = head.getFiles().values();
            for (int i = 0; i < committed.size(); i++) {
                reference.put(committed.get(i).getPath(), committed.get(i).getHash());
            }
        }
        MyArrayList<StagingEntry> entries = repo.getStagingArea().getAll();
        MyArrayList<String> staged = new MyArrayList<>();
        for (int i = 0; i < entries.size(); i++) {
            StagingEntry entry = entries.get(i);
            if (entry.getType() == ChangeType.DELETED) {
                reference.remove(entry.getPath());
                staged.add("deleted: " + entry.getPath());
            } else {
                reference.put(entry.getPath(), entry.getHash());
                String label = entry.getType() == ChangeType.ADDED ? "new" : "modified";
                staged.add(label + ": " + entry.getPath());
            }
        }
        MyArrayList<String> modified = new MyArrayList<>();
        MyArrayList<String> untracked = new MyArrayList<>();
        MyArrayList<String> deleted = new MyArrayList<>();
        MyArrayList<String> workspace = store.listWorkspaceFiles();
        for (int i = 0; i < workspace.size(); i++) {
            String path = workspace.get(i);
            String refHash = reference.get(path);
            if (refHash == null) {
                untracked.add(path);
            } else if (!hasher.hashBlob(store.readWorkspaceFile(path)).equals(refHash)) {
                modified.add(path);
            }
        }
        MyArrayList<String> refPaths = reference.keys();
        for (int i = 0; i < refPaths.size(); i++) {
            if (!store.workspaceFileExists(refPaths.get(i))) {
                deleted.add(refPaths.get(i));
            }
        }
        StringBuilder sb = new StringBuilder();
        if (repo.isDetached()) {
            sb.append("HEAD detached at ").append(repo.getHeadValue()).append('\n');
        } else {
            sb.append("On branch ").append(repo.getCurrentBranch()).append('\n');
        }
        if (repo.hasMergeInProgress()) {
            MergeState merge = repo.getMergeState();
            sb.append("Merge in progress: '").append(merge.getSourceBranch()).append("' into '").append(merge.getTargetBranch()).append("'\n");
            appendSection(sb, "Unresolved conflicts", merge.unresolvedPaths());
        }
        appendSection(sb, "Staged", staged);
        appendSection(sb, "Modified", modified);
        appendSection(sb, "Deleted", deleted);
        appendSection(sb, "Untracked", untracked);
        boolean clean = staged.isEmpty() && modified.isEmpty() && deleted.isEmpty() && untracked.isEmpty();
        if (clean && !repo.hasMergeInProgress()) {
            sb.append("Nothing to commit, working tree clean\n");
        }
        return sb.toString().trim();
    }

    public String rm(String rawPath) {
        Repository repo = context.requireRepository();
        RepositoryStore store = context.getStore();
        String path = normalize(rawPath);
        if (path.isEmpty()) {
            throw new InvalidInputException("Path must be a file");
        }
        Commit head = repo.getHeadCommit();
        StagingArea staging = repo.getStagingArea();
        TrackedFile committed = head == null ? null : head.getFiles().get(path);
        StagingEntry entry = staging.get(path);
        boolean stagedNew = committed == null && entry != null && entry.getType() != ChangeType.DELETED;
        if (committed == null && !stagedNew) {
            throw new InvalidInputException("File is not tracked: " + rawPath);
        }
        if (store.workspaceFileExists(path)) {
            store.deleteWorkspaceFile(path);
        }
        if (stagedNew) {
            unstage(store, staging, path);
        } else {
            store.deleteStagingFile(path);
            staging.put(new StagingEntry(path, ChangeType.DELETED, null));
        }
        context.save();
        return "Removed " + path;
    }

    public String lsFiles() {
        Repository repo = context.requireRepository();
        AVLTree<String, String> set = new AVLTree<>();
        Commit head = repo.getHeadCommit();
        if (head != null) {
            MyArrayList<String> keys = head.getFiles().keys();
            for (int i = 0; i < keys.size(); i++) {
                set.put(keys.get(i), keys.get(i));
            }
        }
        MyArrayList<StagingEntry> entries = repo.getStagingArea().getAll();
        for (int i = 0; i < entries.size(); i++) {
            StagingEntry entry = entries.get(i);
            if (entry.getType() == ChangeType.DELETED) {
                set.remove(entry.getPath());
            } else {
                set.put(entry.getPath(), entry.getPath());
            }
        }
        MyArrayList<String> paths = set.keys();
        if (paths.isEmpty()) {
            return "No tracked files";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < paths.size(); i++) {
            sb.append(paths.get(i)).append('\n');
        }
        return sb.toString().trim();
    }

    public String restore(String rawPath, boolean stagedOnly) {
        Repository repo = context.requireRepository();
        RepositoryStore store = context.getStore();
        String path = normalize(rawPath);
        if (path.isEmpty()) {
            throw new InvalidInputException("Path must be a file");
        }
        StagingArea staging = repo.getStagingArea();
        StagingEntry entry = staging.get(path);
        if (stagedOnly) {
            if (entry == null) {
                throw new InvalidInputException("File is not staged: " + rawPath);
            }
            unstage(store, staging, path);
            context.save();
            return "Unstaged " + path;
        }
        if (entry != null) {
            if (entry.getType() == ChangeType.DELETED) {
                if (store.workspaceFileExists(path)) {
                    store.deleteWorkspaceFile(path);
                }
            } else {
                store.writeWorkspaceFile(path, store.readStagingFile(path));
            }
            return "Restored " + path;
        }
        Commit head = repo.getHeadCommit();
        TrackedFile committed = head == null ? null : head.getFiles().get(path);
        if (committed == null) {
            throw new InvalidInputException("File is not tracked: " + rawPath);
        }
        store.writeWorkspaceFile(path, store.readCommitFile(head, path));
        return "Restored " + path;
    }

    public boolean isClean() {
        Repository repo = context.requireRepository();
        RepositoryStore store = context.getStore();
        if (!repo.getStagingArea().isEmpty()) {
            return false;
        }
        Commit head = repo.getHeadCommit();
        MyArrayList<String> workspace = store.listWorkspaceFiles();
        int matched = 0;
        for (int i = 0; i < workspace.size(); i++) {
            String path = workspace.get(i);
            TrackedFile file = head == null ? null : head.getFiles().get(path);
            if (file == null) {
                return false;
            }
            if (!hasher.hashBlob(store.readWorkspaceFile(path)).equals(file.getHash())) {
                return false;
            }
            matched++;
        }
        int tracked = head == null ? 0 : head.getFiles().size();
        return matched == tracked;
    }

    private void appendSection(StringBuilder sb, String title, MyArrayList<String> lines) {
        if (lines.isEmpty()) {
            return;
        }
        sb.append(title).append(":\n");
        for (int i = 0; i < lines.size(); i++) {
            sb.append("    ").append(lines.get(i)).append('\n');
        }
    }

    private MyArrayList<String> trackedPaths(Repository repo) {
        AVLTree<String, String> set = new AVLTree<>();
        Commit head = repo.getHeadCommit();
        if (head != null) {
            MyArrayList<String> keys = head.getFiles().keys();
            for (int i = 0; i < keys.size(); i++) {
                set.put(keys.get(i), keys.get(i));
            }
        }
        MyArrayList<StagingEntry> entries = repo.getStagingArea().getAll();
        for (int i = 0; i < entries.size(); i++) {
            set.put(entries.get(i).getPath(), entries.get(i).getPath());
        }
        return set.keys();
    }

    private void unstage(RepositoryStore store, StagingArea staging, String path) {
        staging.remove(path);
        store.deleteStagingFile(path);
    }

    private boolean inScope(String path, String scope) {
        return scope.isEmpty() || path.equals(scope) || path.startsWith(scope + "/");
    }

    private String normalize(String raw) {
        String p = raw.trim().replace('\\', '/');
        while (p.startsWith("./")) {
            p = p.substring(2);
        }
        while (p.length() > 1 && p.endsWith("/")) {
            p = p.substring(0, p.length() - 1);
        }
        if (p.isEmpty()) {
            throw new InvalidInputException("Path must not be empty");
        }
        if (p.equals(".")) {
            return "";
        }
        String[] parts = p.split("/");
        for (String part : parts) {
            if (part.equals("..")) {
                throw new InvalidInputException("Path is outside of the project folder: " + raw);
            }
        }
        if (p.equals(REPO_DIR) || p.startsWith(REPO_DIR + "/")) {
            throw new InvalidInputException("The repository folder cannot be used: " + raw);
        }
        return p;
    }
}
