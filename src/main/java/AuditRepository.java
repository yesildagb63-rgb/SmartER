
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;

public class AuditRepository {

    public void log(
        Long userId,
        String action,
        Long targetId,
        String details,
        boolean success
    ) {

        String sql = """
            INSERT INTO audit_logs
            (user_id, action, target_id, details, success)
            VALUES (?, ?, ?, ?, ?)
            """;

        try (
            Connection connection =
                DatabaseManager.getConnection();

            PreparedStatement statement =
                connection.prepareStatement(sql)
        ) {

            if (userId == null) {

                statement.setNull(1, Types.BIGINT);

            } else {

                statement.setLong(1, userId);
            }

            statement.setString(2, action);

            if (targetId == null) {

                statement.setNull(3, Types.BIGINT);

            } else {

                statement.setLong(3, targetId);
            }

            statement.setString(4, details);

            statement.setBoolean(5, success);

            statement.executeUpdate();

        } catch (SQLException ex) {

            throw new IllegalStateException(
                "Audit log could not be saved.", ex
            );
        }
    }
}
