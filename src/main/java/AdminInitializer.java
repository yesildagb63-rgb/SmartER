
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AdminInitializer
    implements CommandLineRunner {

    private final UserRepository userRepository;

    private final AuthService authService;

    public AdminInitializer(
        UserRepository userRepository,
        AuthService authService
    ) {

        this.userRepository = userRepository;
        this.authService = authService;
    }

    @Override
    public void run(String... args) {

        if (userRepository.countUsers() > 0) {

            System.out.println(
                "SmartER user database ready."
            );

            return;
        }

        String tc = System.getenv(
            "SMARTER_ADMIN_TC"
        );

        String password = System.getenv(
            "SMARTER_ADMIN_PASSWORD"
        );

        if (tc == null || password == null) {

            throw new IllegalStateException(
                "Initial administrator credentials are missing."
            );
        }

        HospitalUser admin =
            authService.createUser(
                tc,
                password,
                "SmartER Administrator",
                UserRole.ADMIN
            );

        System.out.println(
            "SmartER administrator created."
        );

        System.out.println(
            "Administrator ID: " + admin.getId()
        );
    }
}
