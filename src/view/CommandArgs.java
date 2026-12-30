package view;

public class CommandArgs {
    private String[] items = new String[8];
    private int size = 0;
    public void add(String item) {
        if (size == items.length) {
            String[] bigger = new String[items.length * 2];
            for (int i = 0; i < size; i++) {
                bigger[i] = items[i];
            }
            items = bigger;
        }
        items[size++] = item;
    }

    public String get(int index) {
        return items[index];
    }

    public int size() {
        return size;
    }
}