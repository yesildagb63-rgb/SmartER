import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import java.nio.charset.StandardCharsets;

public final class PasswordService {

    private final BCryptPasswordEncoder encoder =
        new BCryptPasswordEncoder(12);

    public String hash(String password) {

        if (password == null
            || password.length() < 12
            || password.getBytes(StandardCharsets.UTF_8).length > 72) {

            throw new IllegalArgumentException(
                "Password must contain at least 12 characters " +
                "and must not exceed 72 UTF-8 bytes."
            );
        }

        return encoder.encode(password);
    }

    public boolean matches(
        String password,
        String passwordHash
    ) {

        if (password == null
            || passwordHash == null
            || password.getBytes(StandardCharsets.UTF_8).length > 72) {

            return false;
        }

        return encoder.matches(
            password, passwordHash
        );
    }
}