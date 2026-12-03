
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;

public final class JwtService {

    private final JwtEncoder encoder;

    private final JwtDecoder decoder;

    private static final String ISSUER = "SmartER";

    private static final long TOKEN_DURATION = 1800;

    public JwtService() {

        String secret = System.getenv(
            "SMARTER_JWT_SECRET"
        );

        if (secret == null || secret.isBlank()) {

            throw new IllegalStateException(
                "JWT secret is missing."
            );
        }

        byte[] key = Base64.getDecoder().decode(secret);

        if (key.length < 32) {

            throw new IllegalStateException(
                "JWT secret must be at least 256 bits."
            );
        }

        SecretKey secretKey = new SecretKeySpec(
            key, "HmacSHA256"
        );

        encoder = new NimbusJwtEncoder(
            new ImmutableSecret<>(secretKey)
        );

        NimbusJwtDecoder jwtDecoder =
            NimbusJwtDecoder.withSecretKey(secretKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();

        jwtDecoder.setJwtValidator(
            JwtValidators.createDefaultWithIssuer(
                ISSUER
            )
        );

        decoder = jwtDecoder;
    }

    public String generateToken(HospitalUser user, long version) {

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
            .issuer(ISSUER)
            .issuedAt(now)
            .expiresAt(now.plusSeconds(TOKEN_DURATION))
            .subject(String.valueOf(user.getId()))
            .id(UUID.randomUUID().toString())
            .claim("role", user.getRole().name())
            .claim("ver", version)
            .build();

        JwsHeader header = JwsHeader
            .with(MacAlgorithm.HS256)
            .build();

        return encoder.encode(
            JwtEncoderParameters.from(
                header, claims
            )
        ).getTokenValue();
    }

    public JwtDecoder getDecoder() {

        return decoder;
    }

    public long getTokenDuration() {

        return TOKEN_DURATION;
    }
}
