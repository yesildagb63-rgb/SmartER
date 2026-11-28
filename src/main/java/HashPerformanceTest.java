
import java.util.Random;
import java.util.Arrays;

public class HashPerformanceTest {

    private static volatile long checksum;

    public static void main(String[] args) {

        int[] sizes = {
            1000,
            10000,
            100000,
            1000000
        };

        testCorrectness();

        System.out.println(
            "\n===== SMARTER HASH TABLE TEST ====="
        );

        for (int size : sizes) {

            runTest(size);
        }
    }

    private static void testCorrectness() {

        PatientHashTable table =
            new PatientHashTable();

        Patient first = new Patient(
            1, "Test A", 30, 1, 1
        );

        Patient second = new Patient(
            17, "Test B", 40, 2, 2
        );

        table.put(first);
        table.put(second);

        check(table.get(1) == first,
            "First patient search");

        check(table.get(17) == second,
            "Collision handling");

        check(table.get(999) == null,
            "Missing patient");

        table.put(new Patient(
            1, "Updated", 31, 1, 1
        ));

        check(table.size() == 2,
            "Duplicate key update");

        check(table.remove(17),
            "Patient removal");

        check(!table.contains(17),
            "Removed patient search");

        for (int i = 100; i < 200; i++) {

            table.put(new Patient(
                i, "Test", 25, 3, i
            ));
        }

        check(table.getResizeCount() > 0,
            "Dynamic resizing");

        for (int i = 100; i < 200; i++) {

            check(table.contains(i),
                "Data preserved after resize");
        }

        System.out.println(
            "Correctness Tests: PASS"
        );
    }

    private static void check(
        boolean condition, String message
    ) {

        if (!condition) {

            throw new AssertionError(message);
        }
    }

    private static void runTest(int n) {

        PatientHashTable hashTable =
            new PatientHashTable();

        MyLinkedList linkedList =
            new MyLinkedList();

        Patient[] patients = new Patient[n];

        for (int i = 0; i < n; i++) {

            patients[i] = new Patient(
                i + 1,
                "Patient-" + (i + 1),
                30,
                (i % 3) + 1,
                i + 1
            );
        }

        long start = System.nanoTime();

        for (Patient patient : patients) {

            hashTable.put(patient);
        }

        long hashInsertTime =
            System.nanoTime() - start;

        start = System.nanoTime();

        for (Patient patient : patients) {

            linkedList.add(patient);
        }

        long listInsertTime =
            System.nanoTime() - start;

        int searchCount = 1000;

        int[] searchIds = new int[searchCount];

        Random random = new Random(42);

        for (int i = 0; i < searchCount; i++) {

            searchIds[i] = random.nextInt(n) + 1;
        }

        // JVM warm-up

        for (int i = 0; i < 3; i++) {

            measureHash(hashTable, searchIds);
            measureList(linkedList, searchIds);
        }

        double[] hashTimes = new double[5];

        double[] listTimes = new double[5];

        for (int i = 0; i < 5; i++) {

            hashTimes[i] =
                measureHash(hashTable, searchIds);

            listTimes[i] =
                measureList(linkedList, searchIds);
        }

        Arrays.sort(hashTimes);

        Arrays.sort(listTimes);

        double hashTime = hashTimes[2];

        double listTime = listTimes[2];

        System.out.println(
            "\n--------------------------------"
        );

        System.out.printf(
            "Patient Count: %,d%n", n
        );

        System.out.println(
            "Search Count: " + searchCount
        );

        System.out.printf(
            "Hash Insert: %.4f ms%n",
            hashInsertTime / 1_000_000.0
        );

        System.out.printf(
            "List Insert: %.4f ms%n",
            listInsertTime / 1_000_000.0
        );

        System.out.printf(
            "Hash Search: %.4f ms%n", hashTime
        );

        System.out.printf(
            "Linked List Search: %.4f ms%n",
            listTime
        );

        if (hashTime > 0) {

            System.out.printf(
                "Search Speed Ratio: %.2fx%n",
                listTime / hashTime
            );
        }

        System.out.println(
            "Hash Capacity: " +
            hashTable.getCapacity()
        );

        System.out.printf(
            "Load Factor: %.4f%n",
            hashTable.getLoadFactor()
        );

        System.out.println(
            "Insert Collisions: " +
            hashTable.getCollisionCount()
        );

        System.out.println(
            "Resize Count: " +
            hashTable.getResizeCount()
        );

        System.out.println(
            "Longest Chain: " +
            hashTable.getLongestChain()
        );

        System.out.println(
            "Result: PASS"
        );
    }

    private static double measureHash(
        PatientHashTable table, int[] ids
    ) {

        long sum = 0;

        long start = System.nanoTime();

        for (int id : ids) {

            Patient patient = table.get(id);

            if (patient == null ||
                patient.getId() != id) {

                throw new AssertionError(
                    "Hash search failed."
                );
            }

            sum += patient.getId();
        }

        long end = System.nanoTime();

        checksum = sum;

        return (end - start) / 1_000_000.0;
    }

    private static double measureList(
        MyLinkedList list, int[] ids
    ) {

        long sum = 0;

        long start = System.nanoTime();

        for (int id : ids) {

            Patient patient = list.search(id);

            if (patient == null ||
                patient.getId() != id) {

                throw new AssertionError(
                    "Linked List search failed."
                );
            }

            sum += patient.getId();
        }

        long end = System.nanoTime();

        checksum = sum;

        return (end - start) / 1_000_000.0;
    }
}
