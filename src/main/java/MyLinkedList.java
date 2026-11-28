
public class MyLinkedList {

    private PatientNode head;
    private PatientNode tail;
    private int size;

    public MyLinkedList() {
        head = null;
        tail = null;
        size = 0;
    }

    // Add completed patient
    public void add(Patient patient) {

        PatientNode newNode = new PatientNode(patient);

        if (head == null) {
            head = tail = newNode;
        } else {
            tail.next = newNode;
            tail = newNode;
        }

        size++;
    }

    // Search patient by ID
    public Patient search(int id) {

        PatientNode current = head;

        while (current != null) {

            if (current.patient.getId() == id) {
                return current.patient;
            }

            current = current.next;
        }

        return null;
    }

    // Delete patient by ID
    public boolean delete(int id) {

        PatientNode current = head;
        PatientNode previous = null;

        while (current != null) {

            if (current.patient.getId() == id) {

                if (previous == null) {
                    head = current.next;
                } else {
                    previous.next = current.next;
                }

                if (current == tail) {
                    tail = previous;
                }

                size--;
                return true;
            }

            previous = current;
            current = current.next;
        }

        return false;
    }

    // Display patient history
    public void display() {

        if (head == null) {
            System.out.println("No completed patients.");
            return;
        }

        PatientNode current = head;

        while (current != null) {

            Patient p = current.patient;

            System.out.println(
                p.getId() + " - " +
                p.getName() +
                " | Age: " + p.getAge() +
                " | Priority: " + p.getPriority()
            );

            current = current.next;
        }
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }
    public Patient[] getPatients() {

    Patient[] result = new Patient[size];

    PatientNode current = head;
    int index = 0;

    while (current != null) {

        result[index++] = current.patient;
        current = current.next;
    }

    return result;
}
}
