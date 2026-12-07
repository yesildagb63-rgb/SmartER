import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.sql.Connection;
import java.sql.SQLException;

public final class DatabaseManager {

    private static final HikariDataSource dataSource;

    static {

        String url = System.getenv().getOrDefault(
            "SMARTER_DB_URL",
            "jdbc:postgresql://localhost:5432/smarter_db"
        );

        String username = System.getenv().getOrDefault(
            "SMARTER_DB_USER", "postgres"
        );

        String password = System.getenv("SMARTER_DB_PASSWORD");

        if (password == null || password.isBlank()) {
            throw new IllegalStateException(
                "Database password is not configured."
            );
        }

        HikariConfig config = new HikariConfig();

        config.setJdbcUrl(url);
        config.setUsername(username);
        config.setPassword(password);

        config.setMaximumPoolSize(20);
        config.setMinimumIdle(2);

        config.setConnectionTimeout(10000);
        config.setIdleTimeout(300000);
        config.setMaxLifetime(1800000);

        config.setPoolName("SmartER-ConnectionPool");

        dataSource = new HikariDataSource(config);
    }

    private DatabaseManager() {
    }

    public static Connection getConnection()
            throws SQLException {
        return dataSource.getConnection();
    }

    public static void shutdown() {
        if (!dataSource.isClosed()) {
            dataSource.close();
        }
    }
}