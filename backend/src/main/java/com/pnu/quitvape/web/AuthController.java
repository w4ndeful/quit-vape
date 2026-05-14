package com.pnu.quitvape.web;

import com.pnu.quitvape.domain.User;
import com.pnu.quitvape.service.AuthService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        AuthService.AuthResult result = authService.register(
                request.email(), request.password(), request.displayName(),
                request.quitDate(), request.dailyVapeCost(), request.cartridgesPerDay());
        return AuthResponse.from(result);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        AuthService.AuthResult result = authService.login(request.email(), request.password());
        return AuthResponse.from(result);
    }

    public record RegisterRequest(
            @Email @NotBlank String email,
            @NotBlank @Size(min = 8, max = 100) String password,
            @NotBlank @Size(max = 120) String displayName,
            LocalDate quitDate,
            @DecimalMin(value = "0.0", inclusive = true) BigDecimal dailyVapeCost,
            @DecimalMin(value = "0.0", inclusive = true) BigDecimal cartridgesPerDay) {}

    public record LoginRequest(
            @Email @NotBlank String email,
            @NotBlank String password) {}

    public record AuthResponse(String token, Long userId, String email, String displayName, User.Role role) {
        static AuthResponse from(AuthService.AuthResult r) {
            User u = r.user();
            return new AuthResponse(r.token(), u.getId(), u.getEmail(), u.getDisplayName(), u.getRole());
        }
    }
}
