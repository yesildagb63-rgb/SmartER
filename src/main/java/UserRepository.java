
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class UserRepository {

    public record LoginRecord(
        HospitalUser user,
        String passwordHash
    ) {}

    public HospitalUser createUser(
        String tcLookup,
        String passwordHash,
        String fullName,
        UserRole role
    ) {

        String sql = """
            INSERT INTO hospital_users
            (tc_lookup, password_hash, full_name, role)
            VALUES (?, ?, ?, ?)
            RETURNING user_id, full_name, role, enabled
            """;

        try (
            Connection connection =
                DatabaseManager.getConnection();

            PreparedStatement statement =
                connection.prepareStatement(sql)
        ) {

            statement.setString(1, tcLookup);
            statement.setString(2, passwordHash);
            statement.setString(3, fullName);
            statement.setString(4, role.name());

            try (
                ResultSet result =
                    statement.executeQuery()
            ) {

                if (result.next()) {
                    return mapUser(result);
                }

                throw new IllegalStateException(
                    "User creation failed."
                );
            }

        } catch (SQLException ex) {

            if ("23505".equals(ex.getSQLState())) {

                throw new IllegalArgumentException(
                    "Identity is already registered."
                );
            }

            throw new IllegalStateException(
                "Cannot create user.", ex
            );
        }
    }

    public LoginRecord findByIdentity(
        String tcLookup
    ) {

        String sql = """
            SELECT user_id, full_name, role,
                   enabled, password_hash
            FROM hospital_users
            WHERE tc_lookup = ?
            """;

        try (
            Connection connection =
                DatabaseManager.getConnection();

            PreparedStatement statement =
                connection.prepareStatement(sql)
        ) {

            statement.setString(1, tcLookup);

            try (
                ResultSet result =
                    statement.executeQuery()
            ) {

                if (result.next()) {

                    return new LoginRecord(
                        mapUser(result),
                        result.getString("password_hash")
                    );
                }

                return null;
            }

        } catch (SQLException ex) {

            throw new IllegalStateException(
                "User lookup failed.", ex
            );
        }
    }

    public HospitalUser findById(long id) {

        String sql = """
            SELECT user_id, full_name, role, enabled
            FROM hospital_users
            WHERE user_id = ?
            """;

        try (
            Connection connection =
                DatabaseManager.getConnection();

            PreparedStatement statement =
                connection.prepareStatement(sql)
        ) {

            statement.setLong(1, id);

            try (
                ResultSet result =
                    statement.executeQuery()
            ) {

                return result.next()
                    ? mapUser(result)
                    : null;
            }

        } catch (SQLException ex) {

            throw new IllegalStateException(
                "User lookup failed.", ex
            );
        }
    }

    public void updateLastLogin(long id) {

        String sql = """
            UPDATE hospital_users
            SET last_login = CURRENT_TIMESTAMP
            WHERE user_id = ?
            """;

        try (
            Connection connection =
                DatabaseManager.getConnection();

            PreparedStatement statement =
                connection.prepareStatement(sql)
        ) {

            statement.setLong(1, id);

            statement.executeUpdate();

        } catch (SQLException ex) {

            throw new IllegalStateException(
                "Cannot update login time.", ex
            );
        }
    }

    public long countUsers() {

        String sql =
            "SELECT COUNT(*) FROM hospital_users";

        try (
            Connection connection =
                DatabaseManager.getConnection();

            PreparedStatement statement =
                connection.prepareStatement(sql);

            ResultSet result =
                statement.executeQuery()
        ) {

            result.next();

            return result.getLong(1);

        } catch (SQLException ex) {

            throw new IllegalStateException(
                "Cannot count users.", ex
            );
        }
    }

    private HospitalUser mapUser(
        ResultSet result
    ) throws SQLException {

        return new HospitalUser(
            result.getLong("user_id"),
            result.getString("full_name"),
            UserRole.valueOf(
                result.getString("role")
            ),
            result.getBoolean("enabled")
        );
    }
}
