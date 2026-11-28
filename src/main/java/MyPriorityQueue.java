
public class MyPriorityQueue {

    private Patient[] heap;
    private int size;

    public MyPriorityQueue() {
        heap = new Patient[10];
        size = 0;
    }

    private boolean higherPriority(Patient a, Patient b) {

        if (a.getPriority() != b.getPriority()) {
            return a.getPriority() < b.getPriority();
        }

        return a.getArrivalOrder() < b.getArrivalOrder();
    }

    private void resize() {

        Patient[] newHeap =
            new Patient[heap.length * 2];

        System.arraycopy(
            heap, 0, newHeap, 0, size
        );

        heap = newHeap;
    }

    private void swap(int i, int j) {

        Patient temp = heap[i];
        heap[i] = heap[j];
        heap[j] = temp;
    }

    public void enqueue(Patient patient) {

        if (patient == null) {
            throw new IllegalArgumentException(
                "Patient cannot be null."
            );
        }

        if (size == heap.length) {
            resize();
        }

        heap[size] = patient;
        size++;

        heapifyUp(size - 1);
    }

    private void heapifyUp(int index) {

        while (index > 0) {

            int parent = (index - 1) / 2;

            if (higherPriority(
                    heap[index], heap[parent])) {

                swap(index, parent);
                index = parent;

            } else {
                break;
            }
        }
    }

    public Patient dequeue() {

        if (isEmpty()) {
            return null;
        }

        Patient patient = heap[0];

        heap[0] = heap[size - 1];
        heap[size - 1] = null;
        size--;

        if (size > 0) {
            heapifyDown(0);
        }

        return patient;
    }

    private void heapifyDown(int index) {

        while (true) {

            int left = 2 * index + 1;
            int right = 2 * index + 2;
            int smallest = index;

            if (left < size &&
                higherPriority(
                    heap[left], heap[smallest])) {

                smallest = left;
            }

            if (right < size &&
                higherPriority(
                    heap[right], heap[smallest])) {

                smallest = right;
            }

            if (smallest == index) {
                break;
            }

            swap(index, smallest);
            index = smallest;
        }
    }

    public Patient peek() {

        return isEmpty() ? null : heap[0];
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public void display() {

        for (int i = 0; i < size; i++) {

            System.out.println(
                heap[i].getId() + " - " +
                heap[i].getName() +
                " | Priority: " +
                heap[i].getPriority()
            );
        }
    }

    public Patient[] getHeapSnapshot() {

        return getHeapSnapshot(size);
    }

    // Limited heap visualization: O(k)
    public Patient[] getHeapSnapshot(int limit) {

        if (limit < 0) {
            throw new IllegalArgumentException(
                "Invalid limit."
            );
        }

        int count = Math.min(limit, size);

        Patient[] result = new Patient[count];

        System.arraycopy(
            heap, 0, result, 0, count
        );

        return result;
    }

    public Patient[] getSortedPatients() {

        return getTopPatients(size);
    }

    // Non-destructive top-k extraction.
    // Time: O(k log(k + 1))
    // Extra space: O(k)
    public Patient[] getTopPatients(int limit) {

        if (limit < 0) {
            throw new IllegalArgumentException(
                "Invalid limit."
            );
        }

        int count = Math.min(limit, size);

        Patient[] result = new Patient[count];

        if (count == 0) {
            return result;
        }

        IndexHeap frontier =
            new IndexHeap(count + 1);

        frontier.add(0);

        for (int i = 0; i < count; i++) {

            int index = frontier.removeMin();

            result[i] = heap[index];

            if (i == count - 1) {
                break;
            }

            long left = 2L * index + 1;
            long right = 2L * index + 2;

            if (left < size) {
                frontier.add((int) left);
            }

            if (right < size) {
                frontier.add((int) right);
            }
        }

        return result;
    }

    // Custom auxiliary min heap of node indices.
    private class IndexHeap {

        private final int[] indices;
        private int length;

        IndexHeap(int capacity) {

            indices = new int[capacity];
            length = 0;
        }

        private boolean higher(int a, int b) {

            return higherPriority(
                heap[a], heap[b]
            );
        }

        private void swapIndices(int a, int b) {

            int temp = indices[a];

            indices[a] = indices[b];
            indices[b] = temp;
        }

        void add(int value) {

            int current = length++;

            indices[current] = value;

            while (current > 0) {

                int parent = (current - 1) / 2;

                if (!higher(
                        indices[current],
                        indices[parent])) {

                    break;
                }

                swapIndices(current, parent);

                current = parent;
            }
        }

        int removeMin() {

            if (length == 0) {
                throw new IllegalStateException(
                    "Frontier is empty."
                );
            }

            int result = indices[0];

            indices[0] = indices[--length];

            int current = 0;

            while (true) {

                int left = 2 * current + 1;
                int right = 2 * current + 2;

                int smallest = current;

                if (left < length &&
                    higher(
                        indices[left],
                        indices[smallest])) {

                    smallest = left;
                }

                if (right < length &&
                    higher(
                        indices[right],
                        indices[smallest])) {

                    smallest = right;
                }

                if (smallest == current) {
                    break;
                }

                swapIndices(current, smallest);

                current = smallest;
            }

            return result;
        }
    }
}
