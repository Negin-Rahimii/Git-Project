package datastructures;

import exceptions.*;

public class BranchTree {
    public static class BranchNode {
        private final String name;
        private final BranchNode parent;
        private final String forkCommitId;
        private final MyLinkedList<String> commits;
        private final MyArrayList<BranchNode> children;
        private BranchNode(String name, BranchNode parent, String forkCommitId) {
            this.name = name;
            this.parent = parent;
            this.forkCommitId = forkCommitId;
            this.commits = new MyLinkedList<>();
            this.children = new MyArrayList<>();
        }
        public String getName() {
            return name;
        }
        public BranchNode getParent() {
            return parent;
        }
        public String getForkCommitId() {
            return forkCommitId;
        }
        public MyLinkedList<String> getCommits() {
            return commits;
        }
        public MyArrayList<BranchNode> getChildren() {
            return children;
        }
    }
    private BranchNode root;
    private final MyHashMap<String, BranchNode> nodes;

    public BranchTree() {
        root = null;
        nodes = new MyHashMap<>();
    }

    public BranchNode createRoot(String name) {
        if (root != null) {
            throw new BranchAlreadyExistsException(name);
        }
        root = new BranchNode(name, null, null);
        nodes.put(name, root);
        return root;
    }

    public BranchNode addBranch(String name, String parentName, String forkCommitId) {
        if (nodes.containsKey(name)) {
            throw new BranchAlreadyExistsException(name);
        }
        BranchNode parent = getBranch(parentName);
        BranchNode node = new BranchNode(name, parent, forkCommitId);
        parent.children.add(node);
        nodes.put(name, node);
        return node;
    }

    public BranchNode getRoot() {
        return root;
    }

    public BranchNode getBranch(String name) {
        BranchNode node = nodes.get(name);
        if (node == null) {
            throw new BranchNotFoundException(name);
        }
        return node;
    }

    public boolean contains(String name) {
        return nodes.containsKey(name);
    }

    public MyArrayList<String> branchNames() {
        MyArrayList<String> result = new MyArrayList<>();
        collectNames(root, result);
        return result;
    }

    public int size() {
        return nodes.size();
    }

    public boolean isEmpty() {
        return root == null;
    }

    public void clear() {
        root = null;
        nodes.clear();
    }

    private void collectNames(BranchNode node, MyArrayList<String> result) {
        if (node == null) {
            return;
        }
        result.add(node.name);
        for (int i = 0; i < node.children.size(); i++) {
            collectNames(node.children.get(i), result);
        }
    }
}