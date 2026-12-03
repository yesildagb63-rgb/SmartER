
import java.time.Instant;

public final class SessionManager {

    private static String token;
    private static long userId;
    private static String fullName;
    private static String role;
    private static Instant expiresAt;

    private SessionManager() {
    }

    public static synchronized void startSession(
            String jwtToken,
            long id,
            String name,
            String userRole,
            long expiresIn) {

        if (jwtToken == null || jwtToken.isBlank()
                || expiresIn <= 0) {
            throw new IllegalArgumentException(
                    "Invalid session data.");
        }

        token = jwtToken;
        userId = id;
        fullName = name;
        role = userRole;
        expiresAt = Instant.now().plusSeconds(expiresIn);
    }

    public static synchronized boolean isLoggedIn() {
        return token != null
                && expiresAt != null
                && Instant.now().isBefore(expiresAt);
    }

    public static synchronized String getToken() {
        return isLoggedIn() ? token : null;
    }

    public static synchronized long getUserId() {
        return userId;
    }

    public static synchronized String getFullName() {
        return fullName;
    }

    public static synchronized String getRole() {
        return role;
    }

    public static synchronized boolean hasRole(String requiredRole) {
        return isLoggedIn()
                && requiredRole != null
                && requiredRole.equals(role);
    }

    public static synchronized boolean canRegisterPatient() {
        return hasRole("ADMIN")
                || hasRole("NURSE")
                || hasRole("RECEPTIONIST");
    }

    public static synchronized boolean canTreatPatient() {
        return hasRole("ADMIN")
                || hasRole("DOCTOR");
    }

    public static synchronized boolean isAdmin() {
        return hasRole("ADMIN");
    }

    public static synchronized long getRemainingSeconds() {

        if (!isLoggedIn()) {
            return 0;
        }

        return Math.max(
                0,
                expiresAt.getEpochSecond()
                        - Instant.now().getEpochSecond()
        );
    }

    public static synchronized void logout() {
        token = null;
        userId = 0;
        fullName = null;
        role = null;
        expiresAt = null;
    }
}
