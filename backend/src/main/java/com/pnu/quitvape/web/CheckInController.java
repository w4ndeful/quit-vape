package com.pnu.quitvape.web;

import com.pnu.quitvape.domain.CheckIn;
import com.pnu.quitvape.domain.User;
import com.pnu.quitvape.service.CheckInService;
import com.pnu.quitvape.service.StreakService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/check-ins")
@RequiredArgsConstructor
public class CheckInController {

    private final CheckInService checkInService;
    private final StreakService streakService;

    @PostMapping
    public CheckInDto submit(@AuthenticationPrincipal User user,
                             @Valid @RequestBody CheckInRequest request) {
        CheckIn saved = checkInService.submit(user, request.date(), request.status(), request.note());
        return CheckInDto.from(saved);
    }

    @GetMapping
    public List<CheckInDto> list(@AuthenticationPrincipal User user,
                                 @RequestParam LocalDate from,
                                 @RequestParam LocalDate to) {
        return checkInService.range(user, from, to).stream().map(CheckInDto::from).toList();
    }

    @GetMapping("/streak")
    public StreakService.StreakInfo streak(@AuthenticationPrincipal User user) {
        return streakService.computeStreak(user);
    }

    public record CheckInRequest(LocalDate date, CheckIn.Status status, String note) {}

    public record CheckInDto(Long id, LocalDate date, CheckIn.Status status, String note) {
        public static CheckInDto from(CheckIn c) {
            return new CheckInDto(c.getId(), c.getCheckDate(), c.getStatus(), c.getNote());
        }
    }
}
