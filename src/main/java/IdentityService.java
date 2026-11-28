import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.Base64;

public final class IdentityService {

    private final SecretKeySpec secretKey;

    public IdentityService() {

        String secret = System.getenv(
            "SMARTER_IDENTITY_SECRET"
        );

        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException(
                "Identity secret is missing."
            );
        }

        byte[] key = Base64.getDecoder().decode(secret);

        if (key.length < 32) {
            throw new IllegalStateException(
                "Identity secret must be at least 256 bits."
            );
        }

        secretKey = new SecretKeySpec(
            key, "HmacSHA256"
        );
    }

    public String protect(String tc) {

        if (!TcKimlikValidator.isValid(tc)) {
            throw new IllegalArgumentException(
                "Invalid identity number."
            );
        }

        try {

            Mac mac = Mac.getInstance("HmacSHA256");

            mac.init(secretKey);

            byte[] hash = mac.doFinal(
                tc.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (java.security.GeneralSecurityException ex) {

            throw new IllegalStateException(
                "Identity protection failed.", ex
            );
        }
    }
}