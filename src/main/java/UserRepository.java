
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import java.util.ArrayList;
import java.util.List;

public class UserRepository {

    public record LoginRecord(
            HospitalUser user,
            String passwordHash, long version
    ) {}

    public record StaffRecord(
            long id,
            String fullName,
            String role,
            boolean enabled,
            String createdAt,
            String lastLogin
    ) {}

    // ================= CREATE USER =================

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

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {
                    return mapUser(result);
                }
            }

            throw new IllegalStateException(
                    "User could not be created."
            );

        } catch (SQLException e) {

            if ("23505".equals(e.getSQLState())) {

                throw new IllegalArgumentException(
                        "An account already exists for this identity."
                );
            }

            throw new IllegalStateException(
                    "User creation failed.", e
            );
        }
    }

    // ================= LOGIN LOOKUP =================

    public LoginRecord findByIdentity(String tcLookup) {

        String sql = """
                SELECT user_id, full_name, role,
                       enabled, password_hash, session_version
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

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {

                    return new LoginRecord(
                            mapUser(result),
                            result.getString("password_hash"), result.getLong("session_version")
                    );
                }
            }

            return null;

        } catch (SQLException e) {

            throw new IllegalStateException(
                    "Identity lookup failed.", e
            );
        }
    }

    // ================= FIND USER =================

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

            try (ResultSet result = statement.executeQuery()) {

                return result.next()
                        ? mapUser(result)
                        : null;
            }

        } catch (SQLException e) {

            throw new IllegalStateException(
                    "User lookup failed.", e
            );
        }
    }

    // ================= STAFF PAGINATION =================

    public List<StaffRecord> findAll(
            int page,
            int size
    ) {

        if (page < 0 || size < 1 || size > 100) {

            throw new IllegalArgumentException(
                    "Invalid pagination parameters."
            );
        }

        String sql = """
                SELECT user_id, full_name, role,
                       enabled, created_at, last_login
                FROM hospital_users
                ORDER BY user_id
                LIMIT ? OFFSET ?
                """;

        List<StaffRecord> users = new ArrayList<>();

        try (
                Connection connection =
                        DatabaseManager.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setInt(1, size);
            statement.setLong(2, (long) page * size);

            try (ResultSet result = statement.executeQuery()) {

                while (result.next()) {

                    users.add(mapStaff(result));
                }
            }

            return users;

        } catch (SQLException e) {

            throw new IllegalStateException(
                    "Staff list could not be loaded.", e
            );
        }
    }

    // ================= UPDATE LOGIN =================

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

        } catch (SQLException e) {

            throw new IllegalStateException(
                    "Login timestamp update failed.", e
            );
        }
    }

    // ================= ACCOUNT STATUS =================

    public boolean setEnabled(
            long userId,
            boolean enabled
    ) {

        String sql = """
                UPDATE hospital_users
                SET enabled = ?, session_version = session_version + 1
                WHERE user_id = ?
                  AND role <> 'ADMIN'
                """;

        try (
                Connection connection =
                        DatabaseManager.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setBoolean(1, enabled);
            statement.setLong(2, userId);

            return statement.executeUpdate() == 1;

        } catch (SQLException e) {

            throw new IllegalStateException(
                    "Account status update failed.", e
            );
        }
    }

    // ================= PASSWORD RESET =================

    public boolean updatePassword(
            long userId,
            String passwordHash
    ) {

        String sql = """
                UPDATE hospital_users
                SET password_hash = ?, session_version = session_version + 1
                WHERE user_id = ?
                  AND role <> 'ADMIN'
                """;

        try (
                Connection connection =
                        DatabaseManager.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setString(1, passwordHash);
            statement.setLong(2, userId);

            return statement.executeUpdate() == 1;

        } catch (SQLException e) {

            throw new IllegalStateException(
                    "Password update failed.", e
            );
        }
    }

    // ================= ROLE UPDATE =================

    public boolean updateRole(
            long userId,
            UserRole role
    ) {

        if (role == null || role == UserRole.ADMIN) {

            throw new IllegalArgumentException(
                    "Invalid staff role."
            );
        }

        String sql = """
                UPDATE hospital_users
                SET role = ?, session_version = session_version + 1
                WHERE user_id = ?
                  AND role <> 'ADMIN'
                """;

        try (
                Connection connection =
                        DatabaseManager.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setString(1, role.name());
            statement.setLong(2, userId);

            return statement.executeUpdate() == 1;

        } catch (SQLException e) {

            throw new IllegalStateException(
                    "Role update failed.", e
            );
        }
    }

    // ================= TOTAL STAFF =================

    public long countUsers() {

        String sql = """
                SELECT COUNT(*)
                FROM hospital_users
                """;

        try (
                Connection connection =
                        DatabaseManager.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql);

                ResultSet result =
                        statement.executeQuery()
        ) {

            return result.next()
                    ? result.getLong(1)
                    : 0;

        } catch (SQLException e) {

            throw new IllegalStateException(
                    "User count failed.", e
            );
        }
    }

    // ================= ACTIVE STAFF =================

    public long countActiveUsers() {

        String sql = """
                SELECT COUNT(*)
                FROM hospital_users
                WHERE enabled = TRUE
                """;

        try (
                Connection connection =
                        DatabaseManager.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql);

                ResultSet result =
                        statement.executeQuery()
        ) {

            return result.next()
                    ? result.getLong(1)
                    : 0;

        } catch (SQLException e) {

            throw new IllegalStateException(
                    "Active user count failed.", e
            );
        }
    }

    // ================= ROLE STATISTICS =================

    public long countByRole(UserRole role) {

        String sql = """
                SELECT COUNT(*)
                FROM hospital_users
                WHERE role = ?
                """;

        try (
                Connection connection =
                        DatabaseManager.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setString(1, role.name());

            try (ResultSet result = statement.executeQuery()) {

                return result.next()
                        ? result.getLong(1)
                        : 0;
            }

        } catch (SQLException e) {

            throw new IllegalStateException(
                    "Role count failed.", e
            );
        }
    }

    // ================= DATA MAPPING =================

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

    private StaffRecord mapStaff(
            ResultSet result
    ) throws SQLException {

        return new StaffRecord(
                result.getLong("user_id"),
                result.getString("full_name"),
                result.getString("role"),
                result.getBoolean("enabled"),
                result.getString("created_at"),
                result.getString("last_login")
        );
    }
}
