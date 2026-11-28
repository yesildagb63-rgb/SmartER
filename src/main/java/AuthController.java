
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    private final UserRepository userRepository;

    public AuthController(
        AuthService authService,
        UserRepository userRepository
    ) {

        this.authService = authService;
        this.userRepository = userRepository;
    }

    public record LoginRequest(

        @NotBlank
        @Size(min = 11, max = 11)
        String tcKimlikNo,

        @NotBlank
        @Size(max = 72)
        String password

    ) {}

    @PostMapping("/login")
    public ResponseEntity<AuthService.LoginResponse> login(
        @Valid @RequestBody LoginRequest request
    ) {

        try {

            AuthService.LoginResponse response =
                authService.login(
                    request.tcKimlikNo(),
                    request.password()
                );

            return ResponseEntity.ok()
                .header("Cache-Control", "no-store")
                .body(response);

        } catch (BadCredentialsException ex) {

            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Invalid credentials."
            );
        }
    }

    @GetMapping("/me")
    public HospitalUser currentUser(
        @AuthenticationPrincipal Jwt jwt
    ) {

        long userId =
            Long.parseLong(jwt.getSubject());

        HospitalUser user =
            userRepository.findById(userId);

        if (user == null || !user.isEnabled()) {

            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED
            );
        }

        return user;
    }
}
