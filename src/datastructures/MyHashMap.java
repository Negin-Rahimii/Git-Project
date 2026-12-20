package datastructures;

public class MyHashMap<K, V> {
    private static class Entry<K, V> {
        private final K key;
        private V value;
        private Entry<K, V> next;

        private Entry(K key, V value, Entry<K, V> next) {
            this.key = key;
            this.value = value;
            this.next = next;
        }
    }

    private static final int DEFAULT_CAPACITY = 16;
    private static final double LOAD_FACTOR = 0.75;
    private Entry<K, V>[] table;
    private int size;

    @SuppressWarnings("unchecked")
    public MyHashMap() {
        table = (Entry<K, V>[]) new Entry[DEFAULT_CAPACITY];
        size = 0;
    }

    public void put(K key, V value) {
        int index = indexFor(key, table.length);
        Entry<K, V> current = table[index];
        while (current != null) {
            if (sameKey(current.key, key)) {
                current.value = value;
                return;
            }
            current = current.next;
        }
        table[index] = new Entry<>(key, value, table[index]);
        size++;
        if (size > table.length * LOAD_FACTOR) {
            resize();
        }
    }

    public V get(K key) {
        Entry<K, V> current = table[indexFor(key, table.length)];
        while (current != null) {
            if (sameKey(current.key, key)) {
                return current.value;
            }
            current = current.next;
        }
        return null;
    }

    public boolean containsKey(K key) {
        Entry<K, V> current = table[indexFor(key, table.length)];
        while (current != null) {
            if (sameKey(current.key, key)) {
                return true;
            }
            current = current.next;
        }
        return false;
    }

    public V remove(K key) {
        int index = indexFor(key, table.length);
        Entry<K, V> current = table[index];
        Entry<K, V> previous = null;
        while (current != null) {
            if (sameKey(current.key, key)) {
                if (previous == null) {
                    table[index] = current.next;
                } else {
                    previous.next = current.next;
                }
                size--;
                return current.value;
            }
            previous = current;
            current = current.next;
        }
        return null;
    }

    public MyArrayList<K> keys() {
        MyArrayList<K> result = new MyArrayList<>();
        for (int i = 0; i < table.length; i++) {
            Entry<K, V> current = table[i];
            while (current != null) {
                result.add(current.key);
                current = current.next;
            }
        }
        return result;
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public void clear() {
        for (int i = 0; i < table.length; i++) {
            table[i] = null;
        }
        size = 0;
    }

    private int hash(K key) {
        int h = 0;
        if (key instanceof String) {
            String s = (String) key;
            for (int i = 0; i < s.length(); i++) {
                h = 31 * h + s.charAt(i);
            }
        } else if (key != null) {
            h = key.hashCode();
        }
        h = h ^ (h >>> 16);
        return h & 0x7fffffff;
    }

    private int indexFor(K key, int length) {
        return hash(key) % length;
    }

    private boolean sameKey(K a, K b) {
        return a == null ? b == null : a.equals(b);
    }

    @SuppressWarnings("unchecked")
    private void resize() {
        Entry<K, V>[] old = table;
        table = (Entry<K, V>[]) new Entry[old.length * 2];
        for (int i = 0; i < old.length; i++) {
            Entry<K, V> current = old[i];
            while (current != null) {
                Entry<K, V> next = current.next;
                int index = indexFor(current.key, table.length);
                current.next = table[index];
                table[index] = current;
                current = next;
            }
        }
    }
}