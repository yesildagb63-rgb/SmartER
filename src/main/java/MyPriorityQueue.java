
public class MyPriorityQueue {

    private Patient[] heap;
    private int size;

    public MyPriorityQueue() {
        heap = new Patient[10];
        size = 0;
    }

    // Compare patient priorities
    private boolean higherPriority(Patient a, Patient b) {

        if (a.getPriority() != b.getPriority()) {
            return a.getPriority() < b.getPriority();
        }

        return a.getArrivalOrder() < b.getArrivalOrder();
    }

    // Increase array capacity
    private void resize() {

        Patient[] newHeap = new Patient[heap.length * 2];

        for (int i = 0; i < size; i++) {
            newHeap[i] = heap[i];
        }

        heap = newHeap;
    }

    // Swap two patients
    private void swap(int i, int j) {

        Patient temp = heap[i];
        heap[i] = heap[j];
        heap[j] = temp;
    }

    // Add patient
    public void enqueue(Patient patient) {

        if (size == heap.length) {
            resize();
        }

        heap[size] = patient;
        size++;

        heapifyUp(size - 1);
    }

    // Move patient upward
    private void heapifyUp(int index) {

        while (index > 0) {

            int parent = (index - 1) / 2;

            if (higherPriority(heap[index], heap[parent])) {

                swap(index, parent);
                index = parent;

            } else {
                break;
            }
        }
    }

    // Remove highest-priority patient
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

    // Restore heap structure
    private void heapifyDown(int index) {

        while (true) {

            int left = 2 * index + 1;
            int right = 2 * index + 2;
            int smallest = index;

            if (left < size &&
                higherPriority(heap[left], heap[smallest])) {

                smallest = left;
            }

            if (right < size &&
                higherPriority(heap[right], heap[smallest])) {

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

        if (isEmpty()) {
            return null;
        }

        return heap[0];
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    // Display internal heap structure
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

    Patient[] result = new Patient[size];

    for (int i = 0; i < size; i++) {
        result[i] = heap[i];
    }

    return result;
}

public Patient[] getSortedPatients() {

    MyPriorityQueue copy = new MyPriorityQueue();

    for (int i = 0; i < size; i++) {
        copy.enqueue(heap[i]);
    }

    Patient[] result = new Patient[size];

    for (int i = 0; i < size; i++) {
        result[i] = copy.dequeue();
    }

    return result;
}
}
