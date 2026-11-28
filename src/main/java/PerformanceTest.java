
import java.util.Random;

public class PerformanceTest {

    public static void main(String[] args) {

        int[] sizes = {100, 1000, 10000, 100000};

        System.out.println("=== SmartER Performance Test ===");

        for (int n : sizes) {

            Patient[] patients = generatePatients(n);

            System.out.println("\nPatient Count: " + n);
            System.out.println("----------------------------");

            testNormalQueue(patients);
            testPriorityQueue(patients);

            if (n <= 10000) {
                testLinearQueue(patients);
            } else {
                System.out.println(
                    "Linear Search: Skipped (O(n^2))"
                );
            }
        }
    }

    private static Patient[] generatePatients(int n) {

        Random random = new Random(42);
        Patient[] patients = new Patient[n];

        for (int i = 0; i < n; i++) {

            patients[i] = new Patient(
                i + 1,
                "Patient " + (i + 1),
                random.nextInt(80) + 1,
                random.nextInt(3) + 1,
                i + 1
            );
        }

        return patients;
    }

    private static void testNormalQueue(Patient[] patients) {

        MyQueue queue = new MyQueue();

        long start = System.nanoTime();

        for (Patient p : patients) {
            queue.enqueue(p);
        }

        while (!queue.isEmpty()) {
            queue.dequeue();
        }

        long end = System.nanoTime();

        printResult("Normal Queue", start, end);
    }

    private static void testPriorityQueue(Patient[] patients) {

        MyPriorityQueue queue = new MyPriorityQueue();

        long start = System.nanoTime();

        for (Patient p : patients) {
            queue.enqueue(p);
        }

        while (!queue.isEmpty()) {
            queue.dequeue();
        }

        long end = System.nanoTime();

        printResult("Priority Queue", start, end);
    }

    private static void testLinearQueue(Patient[] patients) {

        LinearPriorityQueue queue =
            new LinearPriorityQueue(patients.length);

        long start = System.nanoTime();

        for (Patient p : patients) {
            queue.enqueue(p);
        }

        while (!queue.isEmpty()) {
            queue.dequeue();
        }

        long end = System.nanoTime();

        printResult("Linear Search", start, end);
    }

    private static void printResult(
            String name, long start, long end) {

        double milliseconds = (end - start) / 1000000.0;

        System.out.printf(
            "%-20s : %.4f ms%n",
            name,
            milliseconds
        );
    }
}
