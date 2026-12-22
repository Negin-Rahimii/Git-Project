package service;

import algorithms.*;
import core.*;
import datastructures.*;
import exceptions.*;
import storage.RepositoryStore;
import java.nio.charset.StandardCharsets;

public class MergeService {
    private final RepositoryContext context;
    private final Hasher hasher;
    private final DiffEngine diffEngine;
    private final WorkspaceService workspaceService;
    private final CommitService commitService;
    private final LcaFinder lcaFinder = new LcaFinder();
    public MergeService(RepositoryContext context, Hasher hasher, DiffEngine diffEngine, WorkspaceService workspaceService, CommitService commitService) {
        this.context = context;
        this.hasher = hasher;
        this.diffEngine = diffEngine;
        this.workspaceService = workspaceService;
        this.commitService = commitService;
    }

    public String merge(String sourceBranch) {
        Repository repo = context.requireRepository();
        RepositoryStore store = context.getStore();
        if (!repo.hasAnyCommit()) {
            throw new NoCommitsYetException();
        }
        if (!repo.getConfig().isUserRegistered()) {
            throw new UserNotRegisteredException();
        }
        if (repo.isDetached()) {
            throw new DetachedHeadException("merge");
        }
        if (repo.hasMergeInProgress()) {
            throw new MergeInProgressException();
        }
        String targetBranch = repo.getCurrentBranch();
        if (!repo.getBranchTree().contains(sourceBranch)) {
            throw new BranchNotFoundException(sourceBranch);
        }
        if (sourceBranch.equals(targetBranch)) {
            throw new InvalidInputException("Cannot merge a branch into itself");
        }
        if (!workspaceService.isClean()) {
            throw new UncommittedChangesException();
        }
        Commit targetTip = repo.getHeadCommit();
        Commit sourceTip = repo.findCommit(repo.getRefTable().get(sourceBranch));
        String baseId = lcaFinder.find(repo, targetTip.getHash(), sourceTip.getHash());
        if (sourceTip.getHash().equals(baseId)) {
            return "Already up to date";
        }
        Commit base = baseId == null ? null : repo.findCommit(baseId);
        MergeState state = new MergeState(sourceBranch, targetBranch, baseId, sourceTip.getHash());
        StagingArea staging = repo.getStagingArea();
        int applied = 0;
        MyArrayList<String> paths = allPaths(base, sourceTip);
        for (int i = 0; i < paths.size(); i++) {
            String path = paths.get(i);
            String baseHash = hashIn(base, path);
            String sourceHash = hashIn(sourceTip, path);
            String targetHash = hashIn(targetTip, path);
            if (Commit.sameHash(baseHash, sourceHash)) {
                continue;
            }
            if (Commit.sameHash(targetHash, baseHash)) {
                applySourceChange(store, staging, sourceTip, path, targetHash, sourceHash);
                applied++;
            } else if (!Commit.sameHash(targetHash, sourceHash)) {
                state.addConflict(new Conflict(path, baseHash, targetHash, sourceHash));
            }
        }
        MyArrayList<Conflict> conflicts = state.getConflicts();
        if (conflicts.isEmpty()) {
            if (applied == 0) {
                return "Already up to date";
            }
            return commitService.createCommit(repo, mergeMessage(sourceBranch, targetBranch));
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < conflicts.size(); i++) {
            writeConflictFile(store, targetTip, sourceTip, conflicts.get(i));
            sb.append("CONFLICT: ").append(conflicts.get(i).getPath()).append('\n');
        }
        repo.setMergeState(state);
        context.save();
        sb.append("Merge stopped; resolve conflicts with \"git conflict resolve\"");
        return sb.toString();
    }

    public String abort() {
        Repository repo = context.requireRepository();
        RepositoryStore store = context.getStore();
        if (!repo.hasMergeInProgress()) {
            throw new NoMergeInProgressException();
        }
        MyArrayList<String> workspace = store.listWorkspaceFiles();
        for (int i = 0; i < workspace.size(); i++) {
            store.deleteWorkspaceFile(workspace.get(i));
        }
        Commit head = repo.getHeadCommit();
        MyArrayList<String> headPaths = head.getFiles().keys();
        for (int i = 0; i < headPaths.size(); i++) {
            store.writeWorkspaceFile(headPaths.get(i), store.readCommitFile(head, headPaths.get(i)));
        }
        repo.getStagingArea().clear();
        store.clearStagingFiles();
        repo.clearMergeState();
        context.save();
        return "Merge aborted";
    }

    public String resolve(String rawPath, String mode) {
        Repository repo = context.requireRepository();
        RepositoryStore store = context.getStore();
        if (!mode.equals("ours") && !mode.equals("theirs") && !mode.equals("manual")) {
            throw new InvalidInputException("Mode must be ours, theirs or manual");
        }
        if (!repo.hasMergeInProgress()) {
            throw new NoMergeInProgressException();
        }
        String path = normalize(rawPath);
        MergeState state = repo.getMergeState();
        Conflict conflict = state.findConflict(path);
        if (conflict == null) {
            throw new InvalidInputException("File is not in conflict: " + rawPath);
        }
        Commit ours = repo.getHeadCommit();
        Commit theirs = repo.findCommit(state.getSourceCommitId());
        byte[] content = null;
        if (mode.equals("ours")) {
            content = conflict.isOursDeleted() ? null : store.readCommitFile(ours, path);
        } else if (mode.equals("theirs")) {
            content = conflict.isTheirsDeleted() ? null : store.readCommitFile(theirs, path);
        } else if (store.workspaceFileExists(path)) {
            content = store.readWorkspaceFile(path);
            if (diffEngine.hasConflictMarkers(text(content))) {
                throw new InvalidInputException("Conflict markers are still in the file: " + rawPath);
            }
        }

        if (!mode.equals("manual")) {
            if (content == null) {
                if (store.workspaceFileExists(path)) {
                    store.deleteWorkspaceFile(path);
                }
            } else {
                store.writeWorkspaceFile(path, content);
            }
        }
        stageResolution(repo, store, conflict, path, content);
        conflict.markResolved();
        if (state.allResolved()) {
            String message = mergeMessage(state.getSourceBranch(), state.getTargetBranch());
            repo.clearMergeState();
            return "Resolved " + path + "\n" + commitService.createCommit(repo, message);
        }
        context.save();
        return "Resolved " + path + " (" + state.unresolvedPaths().size() + " conflict(s) left)";
    }

    private void stageResolution(Repository repo, RepositoryStore store, Conflict conflict, String path, byte[] content) {
        StagingArea staging = repo.getStagingArea();
        String resultHash = content == null ? null : hasher.hashBlob(content);
        String headHash = conflict.getOursHash();
        if (Commit.sameHash(resultHash, headHash)) {
            staging.remove(path);
            store.deleteStagingFile(path);
        } else if (resultHash == null) {
            store.deleteStagingFile(path);
            staging.put(new StagingEntry(path, ChangeType.DELETED, null));
        } else {
            store.writeStagingFile(path, content);
            ChangeType type = headHash == null ? ChangeType.ADDED : ChangeType.MODIFIED;
            staging.put(new StagingEntry(path, type, resultHash));
        }
    }

    private void applySourceChange(RepositoryStore store, StagingArea staging, Commit sourceTip, String path, String targetHash, String sourceHash) {
        if (sourceHash == null) {
            store.deleteWorkspaceFile(path);
            store.deleteStagingFile(path);
            staging.put(new StagingEntry(path, ChangeType.DELETED, null));
            return;
        }
        byte[] content = store.readCommitFile(sourceTip, path);
        store.writeWorkspaceFile(path, content);
        store.writeStagingFile(path, content);
        ChangeType type = targetHash == null ? ChangeType.ADDED : ChangeType.MODIFIED;
        staging.put(new StagingEntry(path, type, sourceHash));
    }

    private void writeConflictFile(RepositoryStore store, Commit targetTip, Commit sourceTip, Conflict conflict) {
        String path = conflict.getPath();
        String ours = conflict.isOursDeleted() ? null : text(store.readCommitFile(targetTip, path));
        String theirs = conflict.isTheirsDeleted() ? null : text(store.readCommitFile(sourceTip, path));
        String content = diffEngine.conflictContent(ours, theirs);
        store.writeWorkspaceFile(path, content.getBytes(StandardCharsets.UTF_8));
    }

    private MyArrayList<String> allPaths(Commit a, Commit b) {
        AVLTree<String, String> set = new AVLTree<>();
        addPaths(set, a);
        addPaths(set, b);
        return set.keys();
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

    private String mergeMessage(String source, String target) {
        return "Merge branch '" + source + "' into '" + target + "'";
    }

    private String text(byte[] bytes) {
        return new String(bytes, StandardCharsets.UTF_8);
    }

    private String normalize(String raw) {
        String p = raw.trim().replace('\\', '/');
        while (p.startsWith("./")) {
            p = p.substring(2);
        }
        return p;
    }
}