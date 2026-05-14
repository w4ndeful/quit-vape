package com.pnu.quitvape.web;

import com.pnu.quitvape.domain.User;
import com.pnu.quitvape.repository.UserRepository;
import jakarta.validation.constraints.DecimalMin;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserRepository userRepository;

    @GetMapping("/me")
    public MeDto me(@AuthenticationPrincipal User user) {
        return MeDto.from(user);
    }

    @PutMapping("/me")
    @Transactional
    public MeDto update(@AuthenticationPrincipal User user,
                        @RequestBody UpdateRequest request) {
        User managed = userRepository.findById(user.getId()).orElseThrow();
        if (request.displayName() != null && !request.displayName().isBlank()) {
            managed.setDisplayName(request.displayName().trim());
        }
        if (request.quitDate() != null) {
            managed.setQuitDate(request.quitDate());
        }
        if (request.dailyVapeCost() != null) {
            managed.setDailyVapeCost(request.dailyVapeCost());
        }
        if (request.cartridgesPerDay() != null) {
            managed.setCartridgesPerDay(request.cartridgesPerDay());
        }
        return MeDto.from(userRepository.save(managed));
    }

    @DeleteMapping("/me")
    @Transactional
    public ResponseEntity<Void> delete(@AuthenticationPrincipal User user) {
        userRepository.deleteById(user.getId());
        SecurityContextHolder.clearContext();
        return ResponseEntity.noContent().build();
    }

    public record UpdateRequest(
            String displayName,
            LocalDate quitDate,
            @DecimalMin(value = "0.0", inclusive = true) BigDecimal dailyVapeCost,
            @DecimalMin(value = "0.0", inclusive = true) BigDecimal cartridgesPerDay) {}

    public record MeDto(Long id, String email, String displayName,
                        LocalDate quitDate, BigDecimal dailyVapeCost,
                        BigDecimal cartridgesPerDay, User.Role role) {
        static MeDto from(User u) {
            return new MeDto(u.getId(), u.getEmail(), u.getDisplayName(),
                    u.getQuitDate(), u.getDailyVapeCost(),
                    u.getCartridgesPerDay(), u.getRole());
        }
    }
}
