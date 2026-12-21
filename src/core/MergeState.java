package core;

import datastructures.MyArrayList;

public class MergeState {
    private final String sourceBranch;
    private final String targetBranch;
    private final String baseCommitId;
    private final String sourceCommitId;
    private final MyArrayList<Conflict> conflicts;
    public MergeState(String sourceBranch, String targetBranch, String baseCommitId, String sourceCommitId) {
        this.sourceBranch = sourceBranch;
        this.targetBranch = targetBranch;
        this.baseCommitId = baseCommitId;
        this.sourceCommitId = sourceCommitId;
        this.conflicts = new MyArrayList<>();
    }

    public String getSourceBranch() {
        return sourceBranch;
    }

    public String getTargetBranch() {
        return targetBranch;
    }

    public String getBaseCommitId() {
        return baseCommitId;
    }

    public String getSourceCommitId() {
        return sourceCommitId;
    }

    public MyArrayList<Conflict> getConflicts() {
        return conflicts;
    }

    public void addConflict(Conflict conflict) {
        conflicts.add(conflict);
    }

    public Conflict findConflict(String path) {
        for (int i = 0; i < conflicts.size(); i++) {
            if (conflicts.get(i).getPath().equals(path)) {
                return conflicts.get(i);
            }
        }
        return null;
    }

    public boolean allResolved() {
        for (int i = 0; i < conflicts.size(); i++) {
            if (!conflicts.get(i).isResolved()) {
                return false;
            }
        }
        return true;
    }

    public MyArrayList<String> unresolvedPaths() {
        MyArrayList<String> result = new MyArrayList<>();
        for (int i = 0; i < conflicts.size(); i++) {
            if (!conflicts.get(i).isResolved()) {
                result.add(conflicts.get(i).getPath());
            }
        }
        return result;
    }
}