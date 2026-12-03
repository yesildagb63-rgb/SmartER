import java.sql.*;
import java.time.Instant;
import org.springframework.security.oauth2.jwt.Jwt;
public final class SessionGuard {
    public static boolean valid(Jwt jwt) {
        if (jwt == null || jwt.getExpiresAt() == null || !Instant.now().isBefore(jwt.getExpiresAt())) return false;
        Object version = jwt.getClaims().get("ver");
        if (!(version instanceof Number n)) return false;
        try (Connection c = DatabaseManager.getConnection(); PreparedStatement s = c.prepareStatement(
                "SELECT enabled, role, session_version FROM hospital_users WHERE user_id = ?")) {
            s.setLong(1, Long.parseLong(jwt.getSubject()));
            try (ResultSet r = s.executeQuery()) {
                return r.next() && r.getBoolean(1) && r.getString(2).equals(jwt.getClaimAsString("role")) && r.getLong(3)==n.longValue();
            }
        } catch (SQLException | RuntimeException e) { return false; }
    }
}
