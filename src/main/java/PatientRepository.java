import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class PatientRepository {

    public void save(Patient patient) {

        String sql = """
            INSERT INTO patients
            (patient_id, full_name, age, priority,
             arrival_order, status)
            VALUES (?, ?, ?, ?, ?, 'WAITING')
            """;

        try (
            Connection connection =
                DatabaseManager.getConnection();

            PreparedStatement statement =
                connection.prepareStatement(sql)
        ) {

            statement.setInt(1, patient.getId());
            statement.setString(2, patient.getName());
            statement.setInt(3, patient.getAge());
            statement.setInt(4, patient.getPriority());
            statement.setLong(5, patient.getArrivalOrder());

            statement.executeUpdate();

        } catch (SQLException e) {
            throw new IllegalStateException(
                "Patient could not be saved.", e
            );
        }
    }

    public void completePatient(int patientId) {

        String sql = """
            UPDATE patients
            SET status = 'COMPLETED',
                completed_at = CURRENT_TIMESTAMP
            WHERE patient_id = ?
              AND status = 'WAITING'
            """;

        try (
            Connection connection =
                DatabaseManager.getConnection();

            PreparedStatement statement =
                connection.prepareStatement(sql)
        ) {

            statement.setInt(1, patientId);

            if (statement.executeUpdate() != 1) {
                throw new IllegalStateException(
                    "Patient is not waiting."
                );
            }

        } catch (SQLException e) {
            throw new IllegalStateException(
                "Patient could not be completed.", e
            );
        }
    }

    public List<Patient> loadWaitingPatients() {

        return loadPatients("""
            SELECT * FROM patients
            WHERE status = 'WAITING'
            ORDER BY arrival_order
            """);
    }

    public List<Patient> loadCompletedPatients() {

        return loadPatients("""
            SELECT * FROM patients
            WHERE status = 'COMPLETED'
            ORDER BY completed_at, patient_id
            """);
    }

    private List<Patient> loadPatients(String sql) {

        List<Patient> patients = new ArrayList<>();

        try (
            Connection connection =
                DatabaseManager.getConnection();

            PreparedStatement statement =
                connection.prepareStatement(sql);

            ResultSet result = statement.executeQuery()
        ) {

            while (result.next()) {

                Patient patient = new Patient(
                    Math.toIntExact(
                        result.getLong("patient_id")
                    ),
                    result.getString("full_name"),
                    result.getInt("age"),
                    result.getInt("priority"),
                    result.getLong("arrival_order")
                );

                patients.add(patient);
            }

            return patients;

        } catch (SQLException e) {
            throw new IllegalStateException(
                "Patients could not be loaded.", e
            );
        }
    }
}