package datastructures;

public class BST<K extends Comparable<K>, V> {
    private static class Node<K, V> {
        private final K key;
        private V value;
        private Node<K, V> left;
        private Node<K, V> right;
        private Node(K key, V value) {
            this.key = key;
            this.value = value;
        }
    }
    private Node<K, V> root;
    private int size;

    public BST() {
        root = null;
        size = 0;
    }

    public void put(K key, V value) {
        if (root == null) {
            root = new Node<>(key, value);
            size++;
            return;
        }
        Node<K, V> current = root;
        while (true) {
            int cmp = key.compareTo(current.key);
            if (cmp == 0) {
                current.value = value;
                return;
            } else if (cmp < 0) {
                if (current.left == null) {
                    current.left = new Node<>(key, value);
                    size++;
                    return;
                }
                current = current.left;
            } else {
                if (current.right == null) {
                    current.right = new Node<>(key, value);
                    size++;
                    return;
                }
                current = current.right;
            }
        }
    }

    public V get(K key) {
        Node<K, V> current = root;
        while (current != null) {
            int cmp = key.compareTo(current.key);
            if (cmp == 0) {
                return current.value;
            }
            current = cmp < 0 ? current.left : current.right;
        }
        return null;
    }

    public boolean containsKey(K key) {
        return get(key) != null;
    }

    public MyArrayList<V> values() {
        MyArrayList<V> result = new MyArrayList<>();
        collectValues(root, result);
        return result;
    }

    public MyArrayList<K> keys() {
        MyArrayList<K> result = new MyArrayList<>();
        collectKeys(root, result);
        return result;
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public void clear() {
        root = null;
        size = 0;
    }

    private void collectValues(Node<K, V> node, MyArrayList<V> result) {
        if (node == null) {
            return;
        }
        collectValues(node.left, result);
        result.add(node.value);
        collectValues(node.right, result);
    }

    private void collectKeys(Node<K, V> node, MyArrayList<K> result) {
        if (node == null) {
            return;
        }
        collectKeys(node.left, result);
        result.add(node.key);
        collectKeys(node.right, result);
    }
}