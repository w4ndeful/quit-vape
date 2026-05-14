package com.pnu.quitvape.service;

import com.pnu.quitvape.domain.CheckIn;
import com.pnu.quitvape.domain.User;
import com.pnu.quitvape.repository.CheckInRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CheckInService {

    private final CheckInRepository checkInRepository;
    private final AchievementService achievementService;

    @Transactional
    public CheckIn submit(User user, LocalDate date, CheckIn.Status status, String note) {
        CheckIn checkIn = checkInRepository.findByUserAndCheckDate(user, date)
                .orElseGet(() -> CheckIn.builder()
                        .user(user)
                        .checkDate(date)
                        .build());
        checkIn.setStatus(status);
        checkIn.setNote(note);
        CheckIn saved = checkInRepository.save(checkIn);

        if (status == CheckIn.Status.CLEAN) {
            achievementService.evaluateForUser(user);
        }
        return saved;
    }

    @Transactional(readOnly = true)
    public List<CheckIn> range(User user, LocalDate from, LocalDate to) {
        return checkInRepository.findRange(user, from, to);
    }
}
