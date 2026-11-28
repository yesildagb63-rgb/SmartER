
import java.util.Random;
import java.util.Arrays;
import java.util.Comparator;

public class OptimizationTest {

    private static volatile int checksum;

    public static void main(String[] args) {

        testCorrectness();

        testPagination();

        testTreatmentConflict();

        benchmark(1000);
        benchmark(10000);
        benchmark(100000);
        benchmark(1000000);

        System.out.println(
            "\nALL OPTIMIZATION TESTS: PASS"
        );
    }

    private static void require(
        boolean condition, String message
    ) {

        if (!condition) {

            throw new IllegalStateException(message);
        }
    }

    private static Patient[] generate(int count) {

        Random random = new Random(42);

        Patient[] patients = new Patient[count];

        for (int i = 0; i < count; i++) {

            patients[i] = new Patient(
                i + 1,
                "Patient " + (i + 1),
                18 + random.nextInt(73),
                1 + random.nextInt(3),
                i + 1L
            );
        }

        return patients;
    }

    private static MyPriorityQueue buildHeap(
        Patient[] patients
    ) {

        MyPriorityQueue queue =
            new MyPriorityQueue();

        for (Patient patient : patients) {

            queue.enqueue(patient);
        }

        return queue;
    }

    private static Patient[] originalAlgorithm(
        MyPriorityQueue queue
    ) {

        MyPriorityQueue copy =
            buildHeap(queue.getHeapSnapshot());

        Patient[] result =
            new Patient[copy.size()];

        for (int i = 0; i < result.length; i++) {

            result[i] = copy.dequeue();
        }

        return result;
    }

    private static void testCorrectness() {

        Patient[] patients = generate(1000);

        MyPriorityQueue queue =
            buildHeap(patients);

        Patient[] before =
            queue.getHeapSnapshot();

        Arrays.sort(
            patients,
            Comparator
                .comparingInt(Patient::getPriority)
                .thenComparingLong(
                    Patient::getArrivalOrder
                )
        );

        int[] limits = {
            0, 1, 2, 31, 50, 100, 1000, 1200
        };

        for (int limit : limits) {

            Patient[] result =
                queue.getTopPatients(limit);

            require(
                result.length ==
                    Math.min(limit, patients.length),
                "Incorrect result length."
            );

            for (int i = 0; i < result.length; i++) {

                require(
                    result[i].getId() ==
                        patients[i].getId(),
                    "Incorrect priority ordering."
                );
            }
        }

        require(
            Arrays.equals(
                before,
                queue.getHeapSnapshot()
            ),
            "Original heap was modified."
        );

        require(
            queue.size() == 1000,
            "Incorrect heap size."
        );

        require(
            new MyPriorityQueue()
                .getTopPatients(50).length == 0,
            "Empty heap test failed."
        );

        System.out.println(
            "Top-K correctness: PASS"
        );

        System.out.println(
            "Original heap preservation: PASS"
        );
    }

    private static void testPagination() {

        MyLinkedList list =
            new MyLinkedList();

        for (Patient patient : generate(100)) {

            list.add(patient);
        }

        Patient[] page =
            list.getPatients(20, 10);

        require(
            page.length == 10,
            "Invalid page length."
        );

        require(
            page[0].getId() == 21,
            "Invalid first patient."
        );

        require(
            page[9].getId() == 30,
            "Invalid last patient."
        );

        require(
            list.getPatients(95, 10).length == 5,
            "Last page failed."
        );

        require(
            list.getPatients(100, 10).length == 0,
            "Out-of-range page failed."
        );

        require(
            list.getRecentPatients(10)[0]
                .getId() == 91,
            "Recent patients failed."
        );

        System.out.println(
            "Linked List pagination: PASS"
        );
    }

    private static void testTreatmentConflict() {

        HospitalManager hospital =
            new HospitalManager();

        Patient first =
            hospital.registerPatient(
                "First Patient", 30, 1
            );

        Patient second =
            hospital.registerPatient(
                "Second Patient", 40, 2
            );

        Patient treated =
            hospital.treatNextPatient(
                first.getId()
            );

        require(
            treated.getId() == first.getId(),
            "Incorrect patient treated."
        );

        boolean blocked = false;

        try {

            hospital.treatNextPatient(
                first.getId()
            );

        } catch (
            HospitalManager.PatientConflictException ex
        ) {

            blocked = true;
        }

        require(
            blocked,
            "Stale patient ID was not blocked."
        );

        require(
            hospital.getNextPatient().getId()
                == second.getId(),
            "Wrong patient was removed."
        );

        require(
            hospital.getCompletedCount() == 1,
            "Invalid completed count."
        );

        System.out.println(
            "Treatment conflict protection: PASS"
        );
    }

    private static double median(long[] values) {

        Arrays.sort(values);

        return values[values.length / 2]
            / 1_000_000.0;
    }

    private static void benchmark(int count) {

        MyPriorityQueue queue =
            buildHeap(generate(count));

        int limit = 50;

        // JVM warm-up
        for (int i = 0; i < 2; i++) {

            checksum =
                originalAlgorithm(queue)[0].getId();

            checksum =
                queue.getTopPatients(limit)[0].getId();
        }

        long[] oldTimes = new long[5];
        long[] newTimes = new long[5];

        for (int i = 0; i < 5; i++) {

            long start = System.nanoTime();

            Patient[] oldResult =
                originalAlgorithm(queue);

            checksum = oldResult[0].getId();

            oldTimes[i] =
                System.nanoTime() - start;

            start = System.nanoTime();

            Patient[] newResult =
                queue.getTopPatients(limit);

            checksum = newResult[0].getId();

            newTimes[i] =
                System.nanoTime() - start;

            for (int j = 0; j < limit; j++) {

                require(
                    oldResult[j].getId()
                        == newResult[j].getId(),
                    "Benchmark result mismatch."
                );
            }
        }

        double oldMs = median(oldTimes);
        double newMs = median(newTimes);

        System.out.println(
            "\n=============================="
        );

        System.out.printf(
            "Total patients: %,d%n", count
        );

        System.out.println(
            "Requested patients: " + limit
        );

        System.out.printf(
            "Original algorithm: %.6f ms%n",
            oldMs
        );

        System.out.printf(
            "Optimized Top-K: %.6f ms%n",
            newMs
        );

        System.out.printf(
            "Speedup: %.2fx%n",
            oldMs / newMs
        );
    }
}
