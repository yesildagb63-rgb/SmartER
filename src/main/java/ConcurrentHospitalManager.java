
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class ConcurrentHospitalManager {

    private final HospitalManager hospital =
        new HospitalManager();

    private final ReentrantReadWriteLock lock =
        new ReentrantReadWriteLock(true);

    public Patient registerPatient(
        String name, int age, int priority
    ) {

        lock.writeLock().lock();

        try {

            return hospital.registerPatient(
                name, age, priority
            );

        } finally {

            lock.writeLock().unlock();
        }
    }

    public Patient treatNextPatient() {

        lock.writeLock().lock();

        try {

            return hospital.treatNextPatient();

        } finally {

            lock.writeLock().unlock();
        }
    }

    public Patient getNextPatient() {

        lock.readLock().lock();

        try {

            return hospital.getNextPatient();

        } finally {

            lock.readLock().unlock();
        }
    }

    public Patient searchPatient(int id) {

        lock.readLock().lock();

        try {

            return hospital.searchPatient(id);

        } finally {

            lock.readLock().unlock();
        }
    }

    public Patient[] getWaitingPatients() {

        lock.readLock().lock();

        try {

            return hospital.getWaitingPatients();

        } finally {

            lock.readLock().unlock();
        }
    }

    public Patient[] getCompletedPatients() {

        lock.readLock().lock();

        try {

            return hospital.getCompletedPatients();

        } finally {

            lock.readLock().unlock();
        }
    }

    public Patient[] getHeapSnapshot() {

        lock.readLock().lock();

        try {

            return hospital.getHeapSnapshot();

        } finally {

            lock.readLock().unlock();
        }
    }

    public int getTotalCount() {

        lock.readLock().lock();

        try {

            return hospital.getTotalCount();

        } finally {

            lock.readLock().unlock();
        }
    }

    public int getWaitingCount() {

        lock.readLock().lock();

        try {

            return hospital.getWaitingCount();

        } finally {

            lock.readLock().unlock();
        }
    }

    public int getCompletedCount() {

        lock.readLock().lock();

        try {

            return hospital.getCompletedCount();

        } finally {

            lock.readLock().unlock();
        }
    }

    public int getCriticalCount() {

        lock.readLock().lock();

        try {

            return hospital.getCriticalCount();

        } finally {

            lock.readLock().unlock();
        }
    }
}
