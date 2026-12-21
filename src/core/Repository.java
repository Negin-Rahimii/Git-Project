package core;

import datastructures.*;

public class Repository {
    public static final String DEFAULT_BRANCH = "main";
    private final BST<String, Commit> commits;
    private final BranchTree branchTree;
    private final RefTable refTable;
    private final StagingArea stagingArea;
    private final Config config;
    private String headValue;
    private boolean detached;
    private MergeState mergeState;
    public Repository() {
        this.commits = new BST<>();
        this.branchTree = new BranchTree();
        this.refTable = new RefTable();
        this.stagingArea = new StagingArea();
        this.config = new Config();
        this.branchTree.createRoot(DEFAULT_BRANCH);
        this.headValue = DEFAULT_BRANCH;
        this.detached = false;
        this.mergeState = null;
    }

    public BST<String, Commit> getCommits() {
        return commits;
    }

    public BranchTree getBranchTree() {
        return branchTree;
    }

    public RefTable getRefTable() {
        return refTable;
    }

    public StagingArea getStagingArea() {
        return stagingArea;
    }

    public Config getConfig() {
        return config;
    }

    public void addCommit(Commit commit) {
        commits.put(commit.getHash(), commit);
    }

    public Commit findCommit(String id) {
        return commits.get(id);
    }

    public boolean hasAnyCommit() {
        return !commits.isEmpty();
    }

    public boolean isDetached() {
        return detached;
    }

    public String getHeadValue() {
        return headValue;
    }

    public String getCurrentBranch() {
        return detached ? null : headValue;
    }

    public void setHeadToBranch(String branchName) {
        this.headValue = branchName;
        this.detached = false;
    }

    public void setHeadToCommit(String commitId) {
        this.headValue = commitId;
        this.detached = true;
    }

    public String getHeadCommitId() {
        if (detached) {
            return headValue;
        }
        return refTable.get(headValue);
    }

    public Commit getHeadCommit() {
        String id = getHeadCommitId();
        return id == null ? null : commits.get(id);
    }

    public boolean hasMergeInProgress() {
        return mergeState != null;
    }

    public MergeState getMergeState() {
        return mergeState;
    }

    public void setMergeState(MergeState mergeState) {
        this.mergeState = mergeState;
    }

    public void clearMergeState() {
        this.mergeState = null;
    }
}