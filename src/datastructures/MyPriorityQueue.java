package datastructures;

import exceptions.EmptyStructureException;

public class MyPriorityQueue<T extends Comparable<T>> {
    private static final int DEFAULT_CAPACITY = 16;
    private Object[] heap;
    private int size;
    public MyPriorityQueue() {
        heap = new Object[DEFAULT_CAPACITY];
        size = 0;
    }

    public void add(T item) {
        if (size == heap.length) {
            grow();
        }
        heap[size] = item;
        siftUp(size);
        size++;
    }

    @SuppressWarnings("unchecked")
    public T peek() {
        if (size == 0) {
            throw new EmptyStructureException("MyPriorityQueue");
        }
        return (T) heap[0];
    }

    @SuppressWarnings("unchecked")
    public T poll() {
        if (size == 0) {
            throw new EmptyStructureException("MyPriorityQueue");
        }
        T top = (T) heap[0];
        size--;
        heap[0] = heap[size];
        heap[size] = null;
        if (size > 0) {
            siftDown(0);
        }
        return top;
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public void clear() {
        for (int i = 0; i < size; i++) {
            heap[i] = null;
        }
        size = 0;
    }

    @SuppressWarnings("unchecked")
    private void siftUp(int index) {
        while (index > 0) {
            int parent = (index - 1) / 2;
            T current = (T) heap[index];
            T parentItem = (T) heap[parent];
            if (current.compareTo(parentItem) <= 0) {
                break;
            }
            swap(index, parent);
            index = parent;
        }
    }

    @SuppressWarnings("unchecked")
    private void siftDown(int index) {
        while (true) {
            int left = 2 * index + 1;
            int right = 2 * index + 2;
            int largest = index;
            if (left < size && ((T) heap[left]).compareTo((T) heap[largest]) > 0) {
                largest = left;
            }
            if (right < size && ((T) heap[right]).compareTo((T) heap[largest]) > 0) {
                largest = right;
            }
            if (largest == index) {
                break;
            }
            swap(index, largest);
            index = largest;
        }
    }

    private void swap(int i, int j) {
        Object temp = heap[i];
        heap[i] = heap[j];
        heap[j] = temp;
    }

    private void grow() {
        Object[] bigger = new Object[heap.length * 2];
        for (int i = 0; i < size; i++) {
            bigger[i] = heap[i];
        }
        heap = bigger;
    }
}