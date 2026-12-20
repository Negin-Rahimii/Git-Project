package datastructures;

public class AVLTree<K extends Comparable<K>, V> {
    private static class Node<K, V> {
        private K key;
        private V value;
        private Node<K, V> left;
        private Node<K, V> right;
        private int height;
        private Node(K key, V value) {
            this.key = key;
            this.value = value;
            this.height = 1;
        }
    }
    private Node<K, V> root;
    private int size;

    public AVLTree() {
        root = null;
        size = 0;
    }

    public void put(K key, V value) {
        root = insert(root, key, value);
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

    public V remove(K key) {
        V old = get(key);
        if (old == null) {
            return null;
        }
        root = delete(root, key);
        size--;
        return old;
    }

    public MyArrayList<K> keys() {
        MyArrayList<K> result = new MyArrayList<>();
        collectKeys(root, result);
        return result;
    }

    public MyArrayList<V> values() {
        MyArrayList<V> result = new MyArrayList<>();
        collectValues(root, result);
        return result;
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public int height() {
        return heightOf(root);
    }

    public void clear() {
        root = null;
        size = 0;
    }

    private Node<K, V> insert(Node<K, V> node, K key, V value) {
        if (node == null) {
            size++;
            return new Node<>(key, value);
        }
        int cmp = key.compareTo(node.key);
        if (cmp < 0) {
            node.left = insert(node.left, key, value);
        } else if (cmp > 0) {
            node.right = insert(node.right, key, value);
        } else {
            node.value = value;
            return node;
        }
        return rebalance(node);
    }

    private Node<K, V> delete(Node<K, V> node, K key) {
        if (node == null) {
            return null;
        }
        int cmp = key.compareTo(node.key);
        if (cmp < 0) {
            node.left = delete(node.left, key);
        } else if (cmp > 0) {
            node.right = delete(node.right, key);
        } else {
            if (node.left == null) {
                return node.right;
            }
            if (node.right == null) {
                return node.left;
            }
            Node<K, V> min = node.right;
            while (min.left != null) {
                min = min.left;
            }
            node.key = min.key;
            node.value = min.value;
            node.right = delete(node.right, min.key);
        }
        return rebalance(node);
    }

    private Node<K, V> rebalance(Node<K, V> node) {
        updateHeight(node);
        int balance = balanceFactor(node);
        if (balance > 1) {
            if (balanceFactor(node.left) < 0) {
                node.left = rotateLeft(node.left);
            }
            return rotateRight(node);
        }
        if (balance < -1) {
            if (balanceFactor(node.right) > 0) {
                node.right = rotateRight(node.right);
            }
            return rotateLeft(node);
        }
        return node;
    }

    private Node<K, V> rotateRight(Node<K, V> y) {
        Node<K, V> x = y.left;
        y.left = x.right;
        x.right = y;
        updateHeight(y);
        updateHeight(x);
        return x;
    }

    private Node<K, V> rotateLeft(Node<K, V> x) {
        Node<K, V> y = x.right;
        x.right = y.left;
        y.left = x;
        updateHeight(x);
        updateHeight(y);
        return y;
    }

    private int heightOf(Node<K, V> node) {
        return node == null ? 0 : node.height;
    }

    private void updateHeight(Node<K, V> node) {
        int l = heightOf(node.left);
        int r = heightOf(node.right);
        node.height = (l > r ? l : r) + 1;
    }

    private int balanceFactor(Node<K, V> node) {
        return node == null ? 0 : heightOf(node.left) - heightOf(node.right);
    }

    private void collectKeys(Node<K, V> node, MyArrayList<K> result) {
        if (node == null) {
            return;
        }
        collectKeys(node.left, result);
        result.add(node.key);
        collectKeys(node.right, result);
    }

    private void collectValues(Node<K, V> node, MyArrayList<V> result) {
        if (node == null) {
            return;
        }
        collectValues(node.left, result);
        result.add(node.value);
        collectValues(node.right, result);
    }
}