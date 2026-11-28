
public class MyQueue {

    private PatientNode front;
    private PatientNode rear;
    private int size;

    public MyQueue() {
        front = null;
        rear = null;
        size = 0;
    }

    // Add patient
    public void enqueue(Patient patient) {

        PatientNode newNode = new PatientNode(patient);

        if (rear == null) {
            front = rear = newNode;
        } else {
            rear.next = newNode;
            rear = newNode;
        }

        size++;
    }

    // Remove first patient
    public Patient dequeue() {

        if (isEmpty()) {
            return null;
        }

        Patient patient = front.patient;
        front = front.next;

        if (front == null) {
            rear = null;
        }

        size--;
        return patient;
    }

    // View first patient
    public Patient peek() {

        if (isEmpty()) {
            return null;
        }

        return front.patient;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public int size() {
        return size;
    }

    // Display waiting patients
    public void display() {

        PatientNode current = front;

        while (current != null) {

            System.out.println(
                current.patient.getId() + " - " +
                current.patient.getName() +
                " | Priority: " +
                current.patient.getPriority()
            );

            current = current.next;
        }
    }
}
