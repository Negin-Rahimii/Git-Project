package core;

import datastructures.*;

public class StagingArea {
    private final AVLTree<String, StagingEntry> entries;
    public StagingArea() {
        this.entries = new AVLTree<>();
    }

    public void put(StagingEntry entry) {
        entries.put(entry.getPath(), entry);
    }

    public StagingEntry get(String path) {
        return entries.get(path);
    }

    public boolean contains(String path) {
        return entries.containsKey(path);
    }

    public void remove(String path) {
        entries.remove(path);
    }

    public MyArrayList<StagingEntry> getAll() {
        return entries.values();
    }

    public int size() {
        return entries.size();
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }

    public void clear() {
        entries.clear();
    }
}