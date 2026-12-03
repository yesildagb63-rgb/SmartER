
import org.springframework.boot.SpringApplication;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

@SpringBootConfiguration
@EnableAutoConfiguration

@Import({

    PatientController.class,

    WebSocketConfig.class,

    SecurityConfig.class,

    AuthController.class,

    AdminInitializer.class, AdminController.class, AdminService.class

})
public class SmartERServer {

    @Bean
    public HospitalManager hospitalManager() {

        return new HospitalManager(true);
    }

    @Bean(destroyMethod = "close")
    public AutoCloseable databaseLifecycle(
        HospitalManager hospital
    ) {

        return DatabaseManager::shutdown;
    }

    public static void main(String[] args) {

        SpringApplication.run(
            SmartERServer.class,
            args
        );
    }
}
