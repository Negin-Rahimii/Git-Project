package core;

import datastructures.*;

public class RefTable {
    private final MyHashMap<String, String> refs;
    public RefTable() {
        this.refs = new MyHashMap<>();
    }

    public void update(String branchName, String commitId) {
        refs.put(branchName, commitId);
    }

    public String get(String branchName) {
        return refs.get(branchName);
    }

    public boolean contains(String branchName) {
        return refs.containsKey(branchName);
    }

    public MyArrayList<String> names() {
        return refs.keys();
    }

    public int size() {
        return refs.size();
    }

    public void clear() {
        refs.clear();
    }
}