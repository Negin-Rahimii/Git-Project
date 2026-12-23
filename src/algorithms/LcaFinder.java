package algorithms;

import core.*;
import datastructures.MyHashMap;

public class LcaFinder {
    public String find(Repository repo, String targetId, String sourceId) {
        MyHashMap<String, Boolean> visited = new MyHashMap<>();
        String id = targetId;
        while (id != null) {
            visited.put(id, Boolean.TRUE);
            id = parentOf(repo, id);
        }
        id = sourceId;
        while (id != null) {
            if (visited.containsKey(id)) {
                return id;
            }
            id = parentOf(repo, id);
        }
        return null;
    }

    private String parentOf(Repository repo, String id) {
        Commit commit = repo.findCommit(id);
        if (commit == null || !commit.hasParent()) {
            return null;
        }
        return commit.getParentHash();
    }

    public boolean isAncestor(Repository repo, String tipId, String candidateId) {
        String id = tipId;
        while (id != null) {
            if (id.equals(candidateId)) {
                return true;
            }
            id = parentOf(repo, id);
        }
        return false;
    }
}