
public class HospitalManager {

    private final MyPriorityQueue waitingPatients =
        new MyPriorityQueue();

    private final MyLinkedList completedPatients =
        new MyLinkedList();

    private final PatientHashTable patientIndex =
        new PatientHashTable();

    private final PatientRepository repository;

    private int nextId = 1;
    private long arrivalOrder = 1;
    private int criticalCount = 0;

    private long revision = 0;

    public HospitalManager() {

        this(false);
    }

    public HospitalManager(boolean persistent) {

        repository = persistent
            ? new PatientRepository()
            : null;

        if (persistent) {

            restorePatients();
        }
    }

    private void restorePatients() {

        for (Patient patient :
                repository.loadWaitingPatients()) {

            waitingPatients.enqueue(patient);
            patientIndex.put(patient);

            if (patient.getPriority() == 1) {

                criticalCount++;
            }

            updateCounters(patient);
        }

        for (Patient patient :
                repository.loadCompletedPatients()) {

            completedPatients.add(patient);
            patientIndex.put(patient);

            updateCounters(patient);
        }
    }

    private void updateCounters(Patient patient) {

        nextId = Math.max(
            nextId,
            Math.addExact(patient.getId(), 1)
        );

        arrivalOrder = Math.max(
            arrivalOrder,
            Math.addExact(
                patient.getArrivalOrder(), 1L
            )
        );
    }

    public synchronized Patient registerPatient(
        String name, int age, int priority
    ) {

        if (name == null || name.isBlank()) {

            throw new IllegalArgumentException(
                "Patient name cannot be empty."
            );
        }

        if (name.trim().length() > 150) {

            throw new IllegalArgumentException(
                "Patient name is too long."
            );
        }

        if (age < 0 || age > 120) {

            throw new IllegalArgumentException(
                "Invalid patient age."
            );
        }

        if (priority < 1 || priority > 3) {

            throw new IllegalArgumentException(
                "Invalid priority level."
            );
        }

        int followingId =
            Math.addExact(nextId, 1);

        long followingOrder =
            Math.addExact(arrivalOrder, 1L);

        Patient patient = new Patient(
            nextId,
            name.trim(),
            age,
            priority,
            arrivalOrder
        );

        if (repository != null) {

            repository.save(patient);
        }

        nextId = followingId;
        arrivalOrder = followingOrder;

        waitingPatients.enqueue(patient);
        patientIndex.put(patient);

        if (priority == 1) {

            criticalCount++;
        }

        revision++;

        return patient;
    }

    // Original method preserved for existing tests.
    public synchronized Patient treatNextPatient() {

        return completeNextPatient();
    }

    // Safe treatment using expected patient ID.
    public synchronized Patient treatNextPatient(
        int expectedPatientId
    ) {

        Patient patient = waitingPatients.peek();

        if (patient == null) {

            return null;
        }

        if (patient.getId() != expectedPatientId) {

            throw new PatientConflictException(
                "Patient queue changed. Refresh and try again."
            );
        }

        return completeNextPatient();
    }

    private Patient completeNextPatient() {

        Patient patient = waitingPatients.peek();

        if (patient == null) {

            return null;
        }

        if (repository != null) {

            repository.completePatient(
                patient.getId()
            );
        }

        waitingPatients.dequeue();

        completedPatients.add(patient);

        if (patient.getPriority() == 1) {

            criticalCount--;
        }

        revision++;

        return patient;
    }

    public synchronized Patient getNextPatient() {

        return waitingPatients.peek();
    }

    public synchronized void showWaitingPatients() {

        waitingPatients.display();
    }

    public synchronized void showCompletedPatients() {

        completedPatients.display();
    }

    public synchronized Patient searchPatient(int id) {

        return completedPatients.search(id);
    }

    public synchronized Patient searchPatientFast(
        int id
    ) {

        return patientIndex.get(id);
    }

    public synchronized int getWaitingCount() {

        return waitingPatients.size();
    }

    public synchronized int getCompletedCount() {

        return completedPatients.size();
    }

    public synchronized int getTotalCount() {

        return patientIndex.size();
    }

    public synchronized int getCriticalCount() {

        return criticalCount;
    }

    public synchronized long getRevision() {

        return revision;
    }

    public synchronized Patient[] getWaitingPatients() {

        return waitingPatients.getSortedPatients();
    }

    public synchronized Patient[] getWaitingPatients(
        int offset, int limit
    ) {

        if (offset < 0 || limit < 0) {

            throw new IllegalArgumentException(
                "Invalid pagination parameters."
            );
        }

        int total = waitingPatients.size();

        if (offset >= total || limit == 0) {

            return new Patient[0];
        }

        int count = Math.min(
            limit, total - offset
        );

        Patient[] top =
            waitingPatients.getTopPatients(
                offset + count
            );

        Patient[] result = new Patient[count];

        System.arraycopy(
            top, offset, result, 0, count
        );

        return result;
    }

    public synchronized Patient[] getTopWaitingPatients(
        int limit
    ) {

        return waitingPatients.getTopPatients(limit);
    }

    public synchronized Patient[] getCompletedPatients() {

        return completedPatients.getPatients();
    }

    public synchronized Patient[] getCompletedPatients(
        int offset, int limit
    ) {

        return completedPatients.getPatients(
            offset, limit
        );
    }

    public synchronized Patient[] getRecentCompletedPatients(
        int limit
    ) {

        return completedPatients.getRecentPatients(
            limit
        );
    }

    public synchronized Patient[] getHeapSnapshot() {

        return waitingPatients.getHeapSnapshot();
    }

    public synchronized Patient[] getHeapSnapshot(
        int limit
    ) {

        return waitingPatients.getHeapSnapshot(limit);
    }

    public synchronized int getHashCapacity() {

        return patientIndex.getCapacity();
    }

    public synchronized double getHashLoadFactor() {

        return patientIndex.getLoadFactor();
    }

    public synchronized long getHashCollisionCount() {

        return patientIndex.getCollisionCount();
    }

    public synchronized int getHashResizeCount() {

        return patientIndex.getResizeCount();
    }

    public synchronized int getHashLongestChain() {

        return patientIndex.getLongestChain();
    }

    public static class PatientConflictException
            extends RuntimeException {

        public PatientConflictException(
            String message
        ) {

            super(message);
        }
    }
}
