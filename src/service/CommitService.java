package service;

import algorithms.Hasher;
import core.*;
import datastructures.*;
import exceptions.*;
import storage.RepositoryStore;

public class CommitService {
    private final RepositoryContext context;
    private final Hasher hasher;
    public CommitService(RepositoryContext context, Hasher hasher) {
        this.context = context;
        this.hasher = hasher;
    }

    public String commit(String message) {
        if (message == null || message.trim().isEmpty()) {
            throw new InvalidInputException("Commit message must not be empty");
        }
        Repository repo = context.requireRepository();
        RepositoryStore store = context.getStore();
        StagingArea staging = repo.getStagingArea();
        if (!repo.getConfig().isUserRegistered()) {
            throw new UserNotRegisteredException();
        }
        if (repo.isDetached()) {
            throw new DetachedHeadException("commit");
        }
        if (repo.hasMergeInProgress()) {
            throw new MergeInProgressException();
        }
        if (staging.isEmpty()) {
            throw new NothingToCommitException();
        }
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
}