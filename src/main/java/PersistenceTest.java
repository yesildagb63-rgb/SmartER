public class PersistenceTest {

    public static void main(String[] args) {

        try {

            HospitalManager hospital =
                new HospitalManager(true);

            System.out.println("Before registration: "
                + hospital.getTotalCount());

            Patient patient = hospital.registerPatient(
                "Persistence Test Patient", 35, 1
            );

            System.out.println("Registered patient ID: "
                + patient.getId());

            HospitalManager restored =
                new HospitalManager(true);

            Patient found = restored.searchPatientFast(
                patient.getId()
            );

            if (found != null) {

                System.out.println(
                    "PASS: Patient restored from database."
                );

                System.out.println(
                    "Patient name: " + found.getName()
                );

                System.out.println(
                    "Total patients: "
                    + restored.getTotalCount()
                );

            } else {

                throw new IllegalStateException(
                    "FAIL: Patient was not restored."
                );
            }

        } finally {

            DatabaseManager.shutdown();
        }
    }
}