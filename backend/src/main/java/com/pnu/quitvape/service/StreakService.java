package com.pnu.quitvape.service;

import com.pnu.quitvape.domain.CheckIn;
import com.pnu.quitvape.domain.User;
import com.pnu.quitvape.repository.CheckInRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
public class StreakService {

    private final CheckInRepository checkInRepository;

    @Transactional(readOnly = true)
    public StreakInfo computeStreak(User user) {
        LocalDate today = LocalDate.now();

        List<CheckIn> recent = checkInRepository.findByUserOrderByCheckDateDesc(user);

        int currentStreak = 0;
        LocalDate cursor = today;
        for (CheckIn checkIn : recent) {
            if (!checkIn.getCheckDate().equals(cursor)) {
                break;
            }
            if (checkIn.getStatus() != CheckIn.Status.CLEAN) {
                break;
            }
            currentStreak++;
            cursor = cursor.minusDays(1);
        }

        long daysSinceQuit = user.getQuitDate() == null
                ? 0
                : ChronoUnit.DAYS.between(user.getQuitDate(), today);

        return new StreakInfo(currentStreak, (int) daysSinceQuit);
    }

    public record StreakInfo(int currentStreak, int daysSinceQuit) {}
}
