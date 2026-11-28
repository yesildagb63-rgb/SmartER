import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class DatabaseTest {

    public static void main(String[] args) {

        System.out.println("SmartER Database Test");
        System.out.println("----------------------------");

        try (
            Connection connection =
                DatabaseManager.getConnection();

            PreparedStatement statement =
                connection.prepareStatement(
                    "SELECT COUNT(*) FROM patients"
                );

            ResultSet result = statement.executeQuery()
        ) {

            System.out.println(
                "Database connection successful!"
            );

            System.out.println(
                "PostgreSQL version: " +
                connection.getMetaData()
                          .getDatabaseProductVersion()
            );

            if (result.next()) {

                System.out.println(
                    "Total patients: " + result.getLong(1)
                );
            }

            System.out.println("SmartER Database Ready!");

        } catch (Exception e) {

            System.out.println("Database connection failed!");
            e.printStackTrace();

        } finally {

            DatabaseManager.shutdown();
        }
    }
}