package com.pnu.quitvape.service;

import com.pnu.quitvape.domain.User;
import com.pnu.quitvape.repository.UserRepository;
import com.pnu.quitvape.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional
    public AuthResult register(String email, String password, String displayName,
                               LocalDate quitDate, BigDecimal dailyVapeCost,
                               BigDecimal cartridgesPerDay) {
        String normalizedEmail = email.trim().toLowerCase();
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        }
        User user = User.builder()
                .email(normalizedEmail)
                .passwordHash(passwordEncoder.encode(password))
                .displayName(displayName)
                .quitDate(quitDate)
                .dailyVapeCost(dailyVapeCost)
                .cartridgesPerDay(cartridgesPerDay)
                .role(User.Role.USER)
                .build();
        userRepository.save(user);
        return new AuthResult(jwtService.issueToken(user), user);
    }

    public AuthResult login(String email, String password) {
        String normalizedEmail = email.trim().toLowerCase();
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials"));
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
        }
        return new AuthResult(jwtService.issueToken(user), user);
    }

    public record AuthResult(String token, User user) {}
}
