
import java.util.Set;
import java.util.Random;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class LoadTest {

    private static final int USERS = 100;

    private static final int PATIENTS_PER_USER = 1000;

    private static final int TOTAL =
        USERS * PATIENTS_PER_USER;

    public static void main(String[] args)
        throws Exception {

        ConcurrentHospitalManager hospital =
            new ConcurrentHospitalManager();

        ExecutorService executor =
            Executors.newFixedThreadPool(USERS);

        Set<Integer> registeredIds =
            ConcurrentHashMap.newKeySet();

        Set<Integer> treatedIds =
            ConcurrentHashMap.newKeySet();

        AtomicInteger duplicateIds =
            new AtomicInteger(0);

        AtomicInteger duplicateTreatments =
            new AtomicInteger(0);

        AtomicInteger treatedCount =
            new AtomicInteger(0);

        try {

            System.out.println(
                "===== SMARTER LOAD TEST ====="
            );

            System.out.println(
                "Concurrent Users: " + USERS
            );

            System.out.println(
                "Total Patients: " + TOTAL
            );

            List<Future<?>> tasks =
                new ArrayList<>();

            long start = System.nanoTime();

            // Concurrent patient registration

            for (int i = 0; i < USERS; i++) {

                final int userId = i;

                tasks.add(executor.submit(() -> {

                    Random random =
                        new Random(userId + 42);

                    for (
                        int j = 0;
                        j < PATIENTS_PER_USER;
                        j++
                    ) {

                        Patient patient =
                            hospital.registerPatient(
                                "Test-" + userId + "-" + j,
                                random.nextInt(100) + 1,
                                random.nextInt(3) + 1
                            );

                        if (!registeredIds.add(
                            patient.getId()
                        )) {

                            duplicateIds.incrementAndGet();
                        }
                    }
                }));
            }

            for (Future<?> task : tasks) {
                task.get();
            }

            long registrationEnd =
                System.nanoTime();

            int waitingAfterRegistration =
                hospital.getWaitingCount();

            tasks.clear();

            long treatmentStart =
                System.nanoTime();

            // Concurrent patient treatment

            for (int i = 0; i < USERS; i++) {

                tasks.add(executor.submit(() -> {

                    while (true) {

                        Patient patient =
                            hospital.treatNextPatient();

                        if (patient == null) {
                            break;
                        }

                        treatedCount.incrementAndGet();

                        if (!treatedIds.add(
                            patient.getId()
                        )) {

                            duplicateTreatments
                                .incrementAndGet();
                        }
                    }
                }));
            }

            for (Future<?> task : tasks) {
                task.get();
            }

            long treatmentEnd =
                System.nanoTime();

            double registrationTime =
                (registrationEnd - start)
                    / 1_000_000_000.0;

            double treatmentTime =
                (treatmentEnd - treatmentStart)
                    / 1_000_000_000.0;

            boolean passed =
                registeredIds.size() == TOTAL
                && waitingAfterRegistration == TOTAL
                && treatedCount.get() == TOTAL
                && registeredIds.equals(treatedIds)
                && duplicateIds.get() == 0
                && duplicateTreatments.get() == 0
                && hospital.getWaitingCount() == 0
                && hospital.getCompletedCount() == TOTAL;

            System.out.println(
                "\n===== TEST RESULTS ====="
            );

            System.out.println(
                "Registered: " + registeredIds.size()
            );

            System.out.println(
                "Treated: " + treatedCount.get()
            );

            System.out.println(
                "Waiting: " + hospital.getWaitingCount()
            );

            System.out.println(
                "Duplicate IDs: " + duplicateIds.get()
            );

            System.out.println(
                "Duplicate Treatments: " +
                duplicateTreatments.get()
            );

            System.out.printf(
                "Registration Time: %.3f seconds%n",
                registrationTime
            );

            System.out.printf(
                "Treatment Time: %.3f seconds%n",
                treatmentTime
            );

            System.out.printf(
                "Registration Throughput: %.2f ops/sec%n",
                TOTAL / registrationTime
            );

            System.out.printf(
                "Treatment Throughput: %.2f ops/sec%n",
                TOTAL / treatmentTime
            );

            System.out.println(
                "FINAL RESULT: " +
                (passed ? "PASS" : "FAIL")
            );

        } finally {

            executor.shutdownNow();
        }
    }
}
