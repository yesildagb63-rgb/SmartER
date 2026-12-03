
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;

import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public IdentityService identityService() {
        return new IdentityService();
    }

    @Bean
    public PasswordService passwordService() {
        return new PasswordService();
    }

    @Bean
    public UserRepository userRepository() {
        return new UserRepository();
    }

    @Bean
    public AuditRepository auditRepository() {
        return new AuditRepository();
    }

    @Bean
    public JwtService jwtService() {
        return new JwtService();
    }

    @Bean
    public JwtDecoder jwtDecoder(JwtService jwtService) {
        return token -> {
            var jwt = jwtService.getDecoder().decode(token);
            if (!SessionGuard.valid(jwt)) throw new org.springframework.security.oauth2.jwt.BadJwtException("Session invalid");
            return jwt;
        };
    }

    @Bean
    public AuthService authService(
        IdentityService identityService,
        PasswordService passwordService,
        UserRepository userRepository,
        JwtService jwtService,
        AuditRepository auditRepository
    ) {

        return new AuthService(
            identityService,
            passwordService,
            userRepository,
            jwtService,
            auditRepository
        );
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {

        JwtGrantedAuthoritiesConverter authorities =
            new JwtGrantedAuthoritiesConverter();

        authorities.setAuthoritiesClaimName("role");
        authorities.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter converter =
            new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(
            authorities
        );

        return converter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
        HttpSecurity http,
        JwtAuthenticationConverter converter
    ) throws Exception {

        http

            .csrf(csrf -> csrf.disable())

            .formLogin(form -> form.disable())

            .httpBasic(basic -> basic.disable())

            .sessionManagement(session ->
                session.sessionCreationPolicy(
                    SessionCreationPolicy.STATELESS
                )
            )

            .authorizeHttpRequests(auth -> auth

                .dispatcherTypeMatchers(jakarta.servlet.DispatcherType.ERROR).permitAll()

                .requestMatchers(
                    HttpMethod.GET,
                    "/api/health"
                ).permitAll()

                .requestMatchers(
                    HttpMethod.POST,
                    "/api/auth/login", "/api/auth/enroll"
                ).permitAll()

                .requestMatchers(
                    "/api/admin/**"
                ).hasRole("ADMIN")

                .requestMatchers(
                    HttpMethod.POST,
                    "/api/patients/treat"
                ).denyAll()

                .requestMatchers(
                    HttpMethod.POST,
                    "/api/patients/treat/*"
                ).hasAnyRole("ADMIN", "DOCTOR")

                .requestMatchers(
                    HttpMethod.POST,
                    "/api/patients"
                ).hasAnyRole(
                    "ADMIN",
                    "NURSE",
                    "RECEPTIONIST"
                )

                .requestMatchers(
                    HttpMethod.GET,
                    "/api/hash/**",
                    "/api/websocket/**",
                    "/api/heap"
                ).hasRole("ADMIN")

                .requestMatchers(
                    HttpMethod.GET,
                    "/api/patients/**",
                    "/api/statistics",
                    "/api/snapshot",
                    "/api/snapshot/**",
                    "/api/revision",
                    "/api/auth/me"
                ).hasAnyRole(
                    "ADMIN",
                    "DOCTOR",
                    "NURSE",
                    "RECEPTIONIST"
                )

                .requestMatchers(
                    "/ws/patients"
                ).authenticated()

                .anyRequest().denyAll()
            )

            .oauth2ResourceServer(oauth ->
                oauth.jwt(jwt ->
                    jwt.jwtAuthenticationConverter(
                        converter
                    )
                )
            );

        return http.build();
    }
}
