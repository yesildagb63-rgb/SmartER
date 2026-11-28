
public class LinearPriorityQueue {

    private Patient[] patients;
    private int size;

    public LinearPriorityQueue(int capacity) {
        patients = new Patient[capacity];
        size = 0;
    }

    public void enqueue(Patient patient) {
        patients[size++] = patient;
    }

    public Patient dequeue() {

        if (size == 0) {
            return null;
        }

        int best = 0;

        for (int i = 1; i < size; i++) {

            Patient a = patients[i];
            Patient b = patients[best];

            if (a.getPriority() < b.getPriority() ||
                (a.getPriority() == b.getPriority() &&
                 a.getArrivalOrder() < b.getArrivalOrder())) {

                best = i;
            }
        }

        Patient result = patients[best];

        patients[best] = patients[size - 1];
        patients[size - 1] = null;

        size--;

        return result;
    }

    public boolean isEmpty() {
        return size == 0;
    }
}
