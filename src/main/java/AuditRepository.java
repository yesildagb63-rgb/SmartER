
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
    public record Entry(long id, Long userId, String action, Long targetId, String details, boolean success, String createdAt) {}
    public java.util.List<Entry> list(int page, int size) {
        var rows = new java.util.ArrayList<Entry>();
        try (var c = DatabaseManager.getConnection(); var s = c.prepareStatement("SELECT log_id,user_id,action,target_id,details,success,created_at FROM audit_logs ORDER BY log_id DESC LIMIT ? OFFSET ?")) {
            s.setInt(1,size); s.setLong(2,(long)page*size);
            try(var r=s.executeQuery()) { while(r.next()) rows.add(new Entry(r.getLong(1),r.getObject(2,Long.class),r.getString(3),r.getObject(4,Long.class),r.getString(5),r.getBoolean(6),r.getString(7))); }
            return rows;
        } catch(SQLException e) { throw new IllegalStateException("Audit list failed",e); }
    }
}
