
import java.util.UUID;

import org.springframework.security.authentication.BadCredentialsException;

public class AuthService {

    private final IdentityService identityService;

    private final PasswordService passwordService;

    private final UserRepository userRepository;

    private final JwtService jwtService;

    private final AuditRepository auditRepository;

    private final String dummyPasswordHash;

    public record LoginResponse(
        String token,
        String tokenType,
        long expiresIn,
        HospitalUser user
    ) {}

    public AuthService(
        IdentityService identityService,
        PasswordService passwordService,
        UserRepository userRepository,
        JwtService jwtService,
        AuditRepository auditRepository
    ) {

        this.identityService = identityService;

        this.passwordService = passwordService;

        this.userRepository = userRepository;

        this.jwtService = jwtService;

        this.auditRepository = auditRepository;

        this.dummyPasswordHash =
            passwordService.hash(
                UUID.randomUUID().toString()
            );
    }

    public LoginResponse login(
        String tc,
        String password
    ) {

        UserRepository.LoginRecord record = null;

        if (TcKimlikValidator.isValid(tc)) {

            String tcLookup =
                identityService.protect(tc);

            record =
                userRepository.findByIdentity(tcLookup);
        }

        String passwordHash = record == null
            ? dummyPasswordHash
            : record.passwordHash();

        boolean passwordValid =
            passwordService.matches(
                password, passwordHash
            );

        if (record == null
            || !passwordValid
            || !record.user().isEnabled()) {

            auditRepository.log(
                null,
                "LOGIN_FAILED",
                null,
                "Invalid credentials",
                false
            );

            throw new BadCredentialsException(
                "Invalid identity number or password."
            );
        }

        HospitalUser user = record.user();

        String token =
            jwtService.generateToken(user, record.version());

        userRepository.updateLastLogin(
            user.getId()
        );

        auditRepository.log(
            user.getId(),
            "LOGIN_SUCCESS",
            null,
            "User authenticated",
            true
        );

        return new LoginResponse(
            token,
            "Bearer",
            jwtService.getTokenDuration(),
            user
        );
    }

    public HospitalUser createUser(
        String tc,
        String password,
        String fullName,
        UserRole role
    ) {

        if (!TcKimlikValidator.isValid(tc)) {

            throw new IllegalArgumentException(
                "Invalid identity number."
            );
        }

        if (fullName == null
            || fullName.isBlank()
            || fullName.trim().length() > 150
            || role == null) {

            throw new IllegalArgumentException(
                "Invalid user information."
            );
        }

        String tcLookup =
            identityService.protect(tc);

        String passwordHash =
            passwordService.hash(password);

        return userRepository.createUser(
            tcLookup,
            passwordHash,
            fullName.trim(),
            role
        );
    }
}
