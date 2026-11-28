
import java.util.Scanner;

public class Main {

    public static void main(String[] args) {

        Scanner scanner = new Scanner(System.in);
        HospitalManager hospital = new HospitalManager();

        while (true) {

            System.out.println("\n==============================");
            System.out.println("    SmartER HOSPITAL SYSTEM");
            System.out.println("==============================");

            System.out.println("1. Register Patient");
            System.out.println("2. Show Waiting Patients");
            System.out.println("3. Treat Next Patient");
            System.out.println("4. View Next Patient");
            System.out.println("5. Completed Patients");
            System.out.println("6. Search Patient History");
            System.out.println("7. Hospital Statistics");
            System.out.println("0. Exit");

            System.out.print("\nSelect an option: ");

            try {

                int choice = Integer.parseInt(
                    scanner.nextLine()
                );

                switch (choice) {

                    case 1:

                        System.out.print("Patient name: ");
                        String name = scanner.nextLine();

                        System.out.print("Patient age: ");
                        int age = Integer.parseInt(
                            scanner.nextLine()
                        );

                        System.out.println("1 - Critical");
                        System.out.println("2 - Urgent");
                        System.out.println("3 - Normal");

                        System.out.print("Priority: ");
                        int priority = Integer.parseInt(
                            scanner.nextLine()
                        );

                        Patient newPatient =
                            hospital.registerPatient(
                                name, age, priority
                            );

                        System.out.println(
                            "Patient registered! ID: " +
                            newPatient.getId()
                        );

                        break;

                    case 2:

                        System.out.println(
                            "\nWaiting Patients (Heap Order):"
                        );

                        hospital.showWaitingPatients();

                        break;

                    case 3:

                        Patient treated =
                            hospital.treatNextPatient();

                        if (treated == null) {

                            System.out.println(
                                "No waiting patients."
                            );

                        } else {

                            System.out.println(
                                "Completed patient: " +
                                treated.getName()
                            );
                        }

                        break;

                    case 4:

                        Patient next =
                            hospital.getNextPatient();

                        if (next == null) {

                            System.out.println(
                                "No waiting patients."
                            );

                        } else {

                            System.out.println(
                                "Next patient: " +
                                next.getName() +
                                " | Priority: " +
                                next.getPriority()
                            );
                        }

                        break;

                    case 5:

                        System.out.println(
                            "\nCompleted Patients:"
                        );

                        hospital.showCompletedPatients();

                        break;

                    case 6:

                        System.out.print("Patient ID: ");

                        int id = Integer.parseInt(
                            scanner.nextLine()
                        );

                        Patient found =
                            hospital.searchPatient(id);

                        if (found == null) {

                            System.out.println(
                                "Patient not found."
                            );

                        } else {

                            System.out.println(
                                "Name: " + found.getName()
                            );

                            System.out.println(
                                "Age: " + found.getAge()
                            );

                            System.out.println(
                                "Priority: " +
                                found.getPriority()
                            );
                        }

                        break;

                    case 7:

                        System.out.println(
                            "\n--- Hospital Statistics ---"
                        );

                        System.out.println(
                            "Total Patients: " +
                            hospital.getTotalCount()
                        );

                        System.out.println(
                            "Waiting Patients: " +
                            hospital.getWaitingCount()
                        );

                        System.out.println(
                            "Completed Patients: " +
                            hospital.getCompletedCount()
                        );

                        break;

                    case 0:

                        System.out.println(
                            "SmartER System Closed."
                        );

                        scanner.close();
                        return;

                    default:

                        System.out.println(
                            "Invalid option."
                        );
                }

            } catch (IllegalArgumentException e) {

                System.out.println(
                    "Invalid input: " + e.getMessage()
                );
            }
        }
    }
}
