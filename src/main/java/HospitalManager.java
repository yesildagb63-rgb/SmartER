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
            nextId, Math.addExact(patient.getId(), 1)
        );

        arrivalOrder = Math.max(
            arrivalOrder,
            Math.addExact(patient.getArrivalOrder(), 1L)
        );
    }

    public synchronized Patient registerPatient(
            String name, int age, int priority) {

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

        nextId++;
        arrivalOrder++;

        waitingPatients.enqueue(patient);
        patientIndex.put(patient);

        if (priority == 1) {
            criticalCount++;
        }

        return patient;
    }

    public synchronized Patient treatNextPatient() {

        Patient patient = waitingPatients.peek();

        if (patient == null) {
            return null;
        }

        if (repository != null) {
            repository.completePatient(patient.getId());
        }

        waitingPatients.dequeue();
        completedPatients.add(patient);

        if (patient.getPriority() == 1) {
            criticalCount--;
        }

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

    public synchronized Patient searchPatientFast(int id) {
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

    public synchronized Patient[] getWaitingPatients() {
        return waitingPatients.getSortedPatients();
    }

    public synchronized Patient[] getCompletedPatients() {
        return completedPatients.getPatients();
    }

    public synchronized Patient[] getHeapSnapshot() {
        return waitingPatients.getHeapSnapshot();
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
}