
public class MyLinkedList {

    private PatientNode head;
    private PatientNode tail;
    private int size;

    public MyLinkedList() {

        head = null;
        tail = null;
        size = 0;
    }

    public void add(Patient patient) {

        PatientNode newNode =
            new PatientNode(patient);

        if (head == null) {

            head = tail = newNode;

        } else {

            tail.next = newNode;
            tail = newNode;
        }

        size++;
    }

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

    public void display() {

        if (head == null) {

            System.out.println(
                "No completed patients."
            );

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

        return getPatients(0, size);
    }

    // Pagination without copying the entire list.
    // Time: O(offset + limit)
    // Extra space: O(limit)
    public Patient[] getPatients(
        int offset, int limit
    ) {

        if (offset < 0 || limit < 0) {

            throw new IllegalArgumentException(
                "Invalid pagination parameters."
            );
        }

        if (offset >= size || limit == 0) {

            return new Patient[0];
        }

        int count = Math.min(
            limit, size - offset
        );

        Patient[] result = new Patient[count];

        PatientNode current = head;

        for (int i = 0; i < offset; i++) {

            current = current.next;
        }

        for (int i = 0; i < count; i++) {

            result[i] = current.patient;

            current = current.next;
        }

        return result;
    }

    public Patient[] getFirstPatients(int limit) {

        return getPatients(0, limit);
    }

    public Patient[] getRecentPatients(int limit) {

        if (limit < 0) {

            throw new IllegalArgumentException(
                "Invalid limit."
            );
        }

        int offset = Math.max(0, size - limit);

        return getPatients(offset, limit);
    }
}
