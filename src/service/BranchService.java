package service;

import core.*;
import datastructures.*;
import exceptions.*;
import storage.RepositoryStore;

public class BranchService {
    private final RepositoryContext context;
    private final WorkspaceService workspaceService;
    private final CommitResolver resolver;
    public BranchService(RepositoryContext context, WorkspaceService workspaceService, CommitResolver resolver) {
        this.context = context;
        this.workspaceService = workspaceService;
        this.resolver = resolver;
    }

    public String createBranch(String name) {
        Repository repo = context.requireRepository();
        if (!repo.hasAnyCommit()) {
            throw new NoCommitsYetException();
        }
        if (repo.isDetached()) {
            throw new DetachedHeadException("branch");
        }
        validateName(name);
        if (repo.getBranchTree().contains(name)) {
            throw new BranchAlreadyExistsException(name);
        }
        String headId = repo.getHeadCommitId();
        repo.getBranchTree().addBranch(name, repo.getCurrentBranch(), headId);
        repo.getRefTable().update(name, headId);
        context.save();
        return "Created branch '" + name + "'";
    }

    public String listBranches() {
        Repository repo = context.requireRepository();
        StringBuilder sb = new StringBuilder();
        if (repo.isDetached()) {
            sb.append("(HEAD detached at ").append(repo.getHeadValue()).append(")\n");
        }
        BranchTree.BranchNode root = repo.getBranchTree().getRoot();
        if (root != null) {
            String active = repo.isDetached() ? null : repo.getCurrentBranch();
            drawNode(sb, root, "", "", active);
        }
        return sb.toString().trim();
    }

    public String checkout(String target) {
        Repository repo = context.requireRepository();
        RepositoryStore store = context.getStore();
        if (!repo.hasAnyCommit()) {
            throw new NoCommitsYetException();
        }
        if (repo.hasMergeInProgress()) {
            throw new MergeInProgressException();
        }
        if (!workspaceService.isClean()) {
            throw new UncommittedChangesException();
        }
        boolean isBranch = repo.getBranchTree().contains(target);
        Commit targetCommit;
        if (isBranch) {
            if (!repo.isDetached() && target.equals(repo.getCurrentBranch())) {
                return "Already on '" + target + "'";
            }
            String id = repo.getRefTable().get(target);
            if (id == null) {
                throw new CommitNotFoundException(target);
            }
            targetCommit = repo.findCommit(id);
        } else {
            targetCommit = resolver.resolve(repo, target);
        }
        Commit current = repo.getHeadCommit();
        if (current != null) {
            MyArrayList<TrackedFile> old = current.getFiles().values();
            for (int i = 0; i < old.size(); i++) {
                store.deleteWorkspaceFile(old.get(i).getPath());
            }
        }
        MyArrayList<TrackedFile> files = targetCommit.getFiles().values();
        for (int i = 0; i < files.size(); i++) {
            String path = files.get(i).getPath();
            store.writeWorkspaceFile(path, store.readCommitFile(targetCommit, path));
        }

        if (isBranch) {
            repo.setHeadToBranch(target);
        } else {
            repo.setHeadToCommit(targetCommit.getHash());
        }
        context.save();

        if (isBranch) {
            return "Switched to branch '" + target + "'";
        }
        return "HEAD is now at " + targetCommit.getHash().substring(0, 7) + " (detached)";
    }

    private void drawNode(StringBuilder sb, BranchTree.BranchNode node, String linePrefix, String childPrefix, String active) {
        sb.append(node.getName().equals(active) ? "* " : "  ");
        sb.append(linePrefix).append(node.getName());
        if (node.getForkCommitId() != null) {
            sb.append("  (fork: ").append(node.getForkCommitId(), 0, 7).append(')');
        }
        sb.append('\n');
        MyArrayList<BranchTree.BranchNode> children = node.getChildren();
        for (int i = 0; i < children.size(); i++) {
            boolean last = i == children.size() - 1;
            drawNode(sb, children.get(i), childPrefix + (last ? "└── " : "├── "), childPrefix + (last ? "    " : "│   "), active);
        }
    }

    private void validateName(String name) {
        if (name == null || name.isEmpty()) {
            throw new InvalidInputException("Branch name must not be empty");
        }
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            boolean ok = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')
                    || (c >= '0' && c <= '9') || c == '-' || c == '_';
            if (!ok) {
                throw new InvalidInputException(
                        "Invalid branch name: only English letters, digits, '-' and '_' are allowed");
            }
        }
    }
}