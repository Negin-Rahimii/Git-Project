package service;

import algorithms.Hasher;
import core.*;
import datastructures.*;
import exceptions.*;
import storage.RepositoryStore;

public class CommitService {
    private final RepositoryContext context;
    private final Hasher hasher;
    private final WorkspaceService workspaceService;
    private final CommitResolver resolver;
    public CommitService(RepositoryContext context, Hasher hasher, WorkspaceService workspaceService, CommitResolver resolver) {
        this.context = context;
        this.hasher = hasher;
        this.workspaceService = workspaceService;
        this.resolver = resolver;
    }

    public String commit(String message) {
        if (message == null || message.trim().isEmpty()) {
            throw new InvalidInputException("Commit message must not be empty");
        }
        Repository repo = context.requireRepository();
        if (!repo.getConfig().isUserRegistered()) {
            throw new UserNotRegisteredException();
        }
        if (repo.isDetached()) {
            throw new DetachedHeadException("commit");
        }
        if (repo.hasMergeInProgress()) {
            throw new MergeInProgressException();
        }
        if (repo.getStagingArea().isEmpty()) {
            throw new NothingToCommitException();
        }
        return createCommit(repo, message);
    }

    public String revert(String rawId) {
        Repository repo = context.requireRepository();
        RepositoryStore store = context.getStore();
        if (!repo.hasAnyCommit()) {
            throw new NoCommitsYetException();
        }
        if (!repo.getConfig().isUserRegistered()) {
            throw new UserNotRegisteredException();
        }
        if (repo.isDetached()) {
            throw new DetachedHeadException("revert");
        }
        if (repo.hasMergeInProgress()) {
            throw new MergeInProgressException();
        }
        if (!workspaceService.isClean()) {
            throw new UncommittedChangesException();
        }
        Commit target = resolver.resolve(repo, rawId);
        Commit head = repo.getHeadCommit();
        if (!isInHistory(repo, head, target.getHash())) {
            throw new InvalidInputException("Commit is not in the history of the current branch: " + rawId);
        }
        Commit parent = target.hasParent() ? repo.findCommit(target.getParentHash()) : null;
        AVLTree<String, String> pathSet = new AVLTree<>();
        addPaths(pathSet, target);
        addPaths(pathSet, parent);
        MyArrayList<String> allPaths = pathSet.keys();
        MyArrayList<String> changed = new MyArrayList<>();
        for (int i = 0; i < allPaths.size(); i++) {
            String path = allPaths.get(i);
            String after = hashIn(target, path);
            String before = hashIn(parent, path);
            if (Commit.sameHash(after, before)) {
                continue;
            }
            if (!Commit.sameHash(hashIn(head, path), after)) {
                throw new RevertNotAllowedException(path);
            }
            changed.add(path);
        }
        if (changed.isEmpty()) {
            throw new InvalidInputException("Commit has no changes to revert");
        }
        StagingArea staging = repo.getStagingArea();
        for (int i = 0; i < changed.size(); i++) {
            String path = changed.get(i);
            String before = hashIn(parent, path);
            String current = hashIn(head, path);
            if (before == null) {
                store.deleteWorkspaceFile(path);
                staging.put(new StagingEntry(path, ChangeType.DELETED, null));
            } else {
                byte[] content = store.readCommitFile(parent, path);
                store.writeWorkspaceFile(path, content);
                store.writeStagingFile(path, content);
                ChangeType type = current == null ? ChangeType.ADDED : ChangeType.MODIFIED;
                staging.put(new StagingEntry(path, type, before));
            }
        }
        return createCommit(repo, "Revert \"" + target.getMessage() + "\"");
    }

    String createCommit(Repository repo, String message) {
        RepositoryStore store = context.getStore();
        StagingArea staging = repo.getStagingArea();
        String branch = repo.getCurrentBranch();
        Commit parent = repo.getHeadCommit();
        String parentId = parent == null ? null : parent.getHash();
        AVLTree<String, TrackedFile> files = new AVLTree<>();
        if (parent != null) {
            MyArrayList<TrackedFile> old = parent.getFiles().values();
            for (int i = 0; i < old.size(); i++) {
                TrackedFile file = old.get(i);
                String source = file.isPointer() ? file.getSourceCommitId() : parent.getHash();
                files.put(file.getPath(), TrackedFile.pointer(file.getPath(), file.getHash(), source));
            }
        }
        MyArrayList<StagingEntry> entries = staging.getAll();
        for (int i = 0; i < entries.size(); i++) {
            StagingEntry entry = entries.get(i);
            if (entry.getType() == ChangeType.DELETED) {
                files.remove(entry.getPath());
            } else {
                files.put(entry.getPath(), TrackedFile.physical(entry.getPath(), entry.getHash()));
            }
        }
        long timestamp = System.currentTimeMillis();
        String author = repo.getConfig().authorString();
        MyArrayList<String> fileEntries = new MyArrayList<>();
        MyArrayList<TrackedFile> all = files.values();
        for (int i = 0; i < all.size(); i++) {
            fileEntries.add(all.get(i).getPath() + ":" + all.get(i).getHash());
        }
        String id = hasher.hashCommit(parentId, fileEntries, author, timestamp, message);
        for (int i = 0; i < entries.size(); i++) {
            StagingEntry entry = entries.get(i);
            if (entry.getType() != ChangeType.DELETED) {
                store.writeCommitFile(id, entry.getPath(), store.readStagingFile(entry.getPath()));
            }
        }
        Commit commit = new Commit(id, parentId, author, timestamp, message, files);
        store.saveCommit(commit);
        repo.addCommit(commit);
        repo.getBranchTree().getBranch(branch).getCommits().addLast(id);
        repo.getRefTable().update(branch, id);
        staging.clear();
        store.clearStagingFiles();
        context.save();
        return "[" + branch + " " + id.substring(0, 7) + "] " + message;
    }

    private boolean isInHistory(Repository repo, Commit head, String id) {
        Commit current = head;
        while (current != null) {
            if (current.getHash().equals(id)) {
                return true;
            }
            current = current.hasParent() ? repo.findCommit(current.getParentHash()) : null;
        }
        return false;
    }

    private void addPaths(AVLTree<String, String> set, Commit commit) {
        if (commit == null) {
            return;
        }
        MyArrayList<String> keys = commit.getFiles().keys();
        for (int i = 0; i < keys.size(); i++) {
            set.put(keys.get(i), keys.get(i));
        }
    }

    private String hashIn(Commit commit, String path) {
        return commit == null ? null : commit.hashOf(path);
    }
}