package datastructures;

import exceptions.*;

public class MyLinkedList<T> {

    public static class Node<T> {
        private final T value;
        private Node<T> prev;
        private Node<T> next;

        private Node(T value) {
            this.value = value;
        }

        public T getValue() {
            return value;
        }

        public Node<T> getPrev() {
            return prev;
        }

        public Node<T> getNext() {
            return next;
        }
    }

    private Node<T> head;
    private Node<T> tail;
    private int size;

    public MyLinkedList() {
        head = null;
        tail = null;
        size = 0;
    }

    public void addLast(T item) {
        Node<T> node = new Node<>(item);
        if (tail == null) {
            head = node;
            tail = node;
        } else {
            node.prev = tail;
            tail.next = node;
            tail = node;
        }
        size++;
    }

    public T getFirst() {
        if (head == null) {
            throw new EmptyStructureException("MyLinkedList");
        }
        return head.value;
    }

    public T getLast() {
        if (tail == null) {
            throw new EmptyStructureException("MyLinkedList");
        }
        return tail.value;
    }

    public T get(int index) {
        if (index < 0 || index >= size) {
            throw new InvalidIndexException(index, size);
        }
        Node<T> current;
        if (index < size / 2) {
            current = head;
            for (int i = 0; i < index; i++) {
                current = current.next;
            }
        } else {
            current = tail;
            for (int i = size - 1; i > index; i--) {
                current = current.prev;
            }
        }
        return current.value;
    }

    public T removeLast() {
        if (tail == null) {
            throw new EmptyStructureException("MyLinkedList");
        }
        T removed = tail.value;
        tail = tail.prev;
        if (tail == null) {
            head = null;
        } else {
            tail.next = null;
        }
        size--;
        return removed;
    }

    public Node<T> getHeadNode() {
        return head;
    }

    public Node<T> getTailNode() {
        return tail;
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public void clear() {
        head = null;
        tail = null;
        size = 0;
    }
}