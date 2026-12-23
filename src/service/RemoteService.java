package service;

import algorithms.LcaFinder;
import core.*;
import datastructures.*;
import exceptions.*;
import storage.RepositoryStore;

public class RemoteService {
    private final RepositoryContext context;
    private final WorkspaceService workspaceService;
    private final LcaFinder lcaFinder = new LcaFinder();
    public RemoteService(RepositoryContext context, WorkspaceService workspaceService) {
        this.context = context;
        this.workspaceService = workspaceService;
    }

    public String remote(String rawPath) {
        Repository repo = context.requireRepository();
        if (rawPath == null || rawPath.trim().isEmpty()) {
            throw new InvalidInputException("Remote path must not be empty");
        }
        String absolute = context.absolutePath(rawPath.trim());
        if (absolute.equals(context.getRootPath())) {
            throw new InvalidInputException("Remote must be a different folder than the project");
        }
        repo.getConfig().setRemotePath(absolute);
        context.save();
        return "Remote set to " + absolute;
    }

    public String push(String branch) {
        Repository repo = context.requireRepository();
        RepositoryStore local = context.getStore();
        if (!repo.hasAnyCommit()) {
            throw new NoCommitsYetException();
        }
        if (repo.hasMergeInProgress()) {
            throw new MergeInProgressException();
        }
        String remotePath = context.requireRemotePath();
        if (!repo.getBranchTree().contains(branch)) {
            throw new BranchNotFoundException(branch);
        }
        String localTip = repo.getRefTable().get(branch);
        if (localTip == null) {
            throw new NoCommitsYetException();
        }
        RepositoryStore remote = context.openStore(remotePath);
        if (!remote.isInitialized()) {
            if (!remote.isRootEmptyOrMissing()) {
                throw new RemoteException("Remote folder is not a mygit repository: " + remotePath);
            }
            remote.initialize();
        }
        Repository remoteRepo = remote.load();
        String remoteTip = remoteRepo.getRefTable().get(branch);
        if (localTip.equals(remoteTip)) {
            return "Everything up-to-date";
        }
        if (remoteTip != null && !lcaFinder.isAncestor(repo, localTip, remoteTip)) {
            throw new RemoteException("Push rejected: remote has new commits. Run 'git pull " + branch + "' first");
        }
        BranchTree.BranchNode node = repo.getBranchTree().getBranch(branch);
        boolean branchIsNew = !remoteRepo.getBranchTree().contains(branch);
        if (branchIsNew && remoteRepo.findCommit(node.getForkCommitId()) == null) {
            throw new RemoteException("Push the parent branch '" + node.getParent().getName() + "' first");
        }
        MyArrayList<Commit> fresh = new MyArrayList<>();
        String id = localTip;
        while (id != null && remoteRepo.findCommit(id) == null) {
            Commit commit = repo.findCommit(id);
            if (commit == null) {
                throw new CommitNotFoundException(id);
            }
            fresh.add(commit);
            id = commit.hasParent() ? commit.getParentHash() : null;
        }
        for (int i = fresh.size() - 1; i >= 0; i--) {
            copyCommit(local, remote, fresh.get(i));
        }if (branchIsNew) {
            remoteRepo.getBranchTree().addBranch(branch, node.getParent().getName(), node.getForkCommitId());
        }
        remoteRepo.getRefTable().update(branch, localTip);
        remote.saveState(remoteRepo);
        return "Pushed " + fresh.size() + " commit(s) to '" + branch + "'";
    }

    public String pull(String branch) {
        Repository repo = context.requireRepository();
        RepositoryStore local = context.getStore();
        String remotePath = context.requireRemotePath();
        if (repo.hasMergeInProgress()) {
            throw new MergeInProgressException();
        }
        if (!workspaceService.isClean()) {
            throw new UncommittedChangesException();
        }
        RepositoryStore remote = context.openStore(remotePath);
        if (!remote.isInitialized()) {
            throw new RemoteException("Remote repository not found: " + remotePath);
        }
        Repository remoteRepo = remote.load();
        String remoteTip = remoteRepo.getRefTable().get(branch);
        if (remoteTip == null) {
            throw new RemoteException("Branch '" + branch + "' does not exist on remote");
        }
        String localTip = repo.getRefTable().get(branch);
        if (remoteTip.equals(localTip)) {
            return "Already up to date";
        }
        if (localTip != null && !lcaFinder.isAncestor(remoteRepo, remoteTip, localTip)) {
            throw new RemoteException("Local branch has unpushed commits. Push them first");
        }
        BranchTree.BranchNode remoteNode = remoteRepo.getBranchTree().getBranch(branch);
        boolean branchIsNew = !repo.getBranchTree().contains(branch);
        if (branchIsNew) {
            BranchTree.BranchNode parent = remoteNode.getParent();
            if (parent == null || !repo.getBranchTree().contains(parent.getName()) || repo.findCommit(remoteNode.getForkCommitId()) == null) {
                throw new RemoteException("Pull the parent branch first");
            }
        }
        MyArrayList<Commit> incoming = new MyArrayList<>();
        String id = remoteTip;
        while (id != null && repo.findCommit(id) == null) {
            Commit commit = remoteRepo.findCommit(id);
            if (commit == null) {
                throw new CommitNotFoundException(id);
            }
            incoming.add(commit);
            id = commit.hasParent() ? commit.getParentHash() : null;
        }
        for (int i = incoming.size() - 1; i >= 0; i--) {
            copyCommit(remote, local, incoming.get(i));
        }
        Commit oldHead = repo.getHeadCommit();
        boolean touchesHead = !repo.isDetached() && branch.equals(repo.getCurrentBranch());
        if (branchIsNew) {
            repo.getBranchTree().addBranch(branch, remoteNode.getParent().getName(), remoteNode.getForkCommitId());
        }
        repo.getRefTable().update(branch, remoteTip);
        context.save();
        context.reload();

        if (touchesHead) {
            if (oldHead != null) {
                MyArrayList<TrackedFile> old = oldHead.getFiles().values();
                for (int i = 0; i < old.size(); i++) {
                    local.deleteWorkspaceFile(old.get(i).getPath());
                }
            }
            writeHeadFiles(context.requireRepository(), local);
        }
        return "Pulled " + incoming.size() + " commit(s) into '" + branch + "'";
    }

    public String clone(String remoteRaw, String localRaw) {
        String remotePath = context.absolutePath(remoteRaw);
        String localPath = context.absolutePath(localRaw);
        if (remotePath.equals(localPath)) {
            throw new InvalidInputException("Source and target folders must be different");
        }
        RepositoryStore remote = context.openStore(remotePath);
        if (!remote.isInitialized()) {
            throw new RemoteException("Remote repository not found: " + remotePath);
        }
        RepositoryStore local = context.openStore(localPath);
        if (!local.isRootEmptyOrMissing()) {
            throw new RemoteException("Target folder must not exist or must be empty: " + localPath);
        }
        Repository remoteRepo = remote.load();
        local.initialize();
        MyArrayList<Commit> all = remoteRepo.getCommits().values();
        for (int i = 0; i < all.size(); i++) {
            copyCommit(remote, local, all.get(i));
        }
        Repository repo = local.load();
        MyArrayList<String> names = remoteRepo.getBranchTree().branchNames();
        for (int i = 0; i < names.size(); i++) {
            String name = names.get(i);
            BranchTree.BranchNode node = remoteRepo.getBranchTree().getBranch(name);
            if (!repo.getBranchTree().contains(name)) {
                repo.getBranchTree().addBranch(name, node.getParent().getName(), node.getForkCommitId());
            }
            String tip = remoteRepo.getRefTable().get(name);
            if (tip != null) {
                repo.getRefTable().update(name, tip);
            }
        }
        repo.getConfig().setRemotePath(remotePath);
        local.saveState(repo);
        context.switchTo(localPath);
        context.reload();
        writeHeadFiles(context.requireRepository(), context.getStore());
        return "Cloned into " + localPath;
    }

    private void writeHeadFiles(Repository repo, RepositoryStore store) {
        Commit head = repo.getHeadCommit();
        if (head == null) {
            return;
        }
        MyArrayList<TrackedFile> files = head.getFiles().values();
        for (int i = 0; i < files.size(); i++) {
            String path = files.get(i).getPath();
            store.writeWorkspaceFile(path, store.readCommitFile(head, path));
        }
    }

    private void copyCommit(RepositoryStore from, RepositoryStore to, Commit commit) {
        MyArrayList<TrackedFile> files = commit.getFiles().values();
        for (int i = 0; i < files.size(); i++) {
            TrackedFile file = files.get(i);
            if (!file.isPointer()) {
                to.writeCommitFile(commit.getHash(), file.getPath(), from.readCommitFile(commit, file.getPath()));
            }
        }
        to.saveCommit(commit);
    }
}