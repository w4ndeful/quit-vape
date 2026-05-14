package com.pnu.quitvape.service;

import com.pnu.quitvape.domain.Achievement;
import com.pnu.quitvape.domain.User;
import com.pnu.quitvape.domain.UserAchievement;
import com.pnu.quitvape.repository.AchievementRepository;
import com.pnu.quitvape.repository.UserAchievementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AchievementService {

    private final StreakService streakService;
    private final AchievementRepository achievementRepository;
    private final UserAchievementRepository userAchievementRepository;

    @Transactional
    public List<Achievement> evaluateForUser(User user) {
        StreakService.StreakInfo streak = streakService.computeStreak(user);
        int days = Math.max(streak.currentStreak(), streak.daysSinceQuit());
        if (days <= 0) return List.of();

        List<Achievement> unlocked = achievementRepository.findUnawarded(user.getId(), days);
        for (Achievement a : unlocked) {
            userAchievementRepository.save(UserAchievement.builder()
                    .user(user)
                    .achievement(a)
                    .build());
        }
        return unlocked;
    }

    @Transactional(readOnly = true)
    public List<AchievementView> listForUser(User user) {
        List<Achievement> all = achievementRepository.findAllByOrderByDaysCleanAsc();
        List<UserAchievement> awarded = userAchievementRepository.findByUserOrderByAwardedAtDesc(user);
        var awardedIds = awarded.stream().map(ua -> ua.getAchievement().getId()).collect(java.util.stream.Collectors.toSet());
        return all.stream()
                .map(a -> new AchievementView(
                        a.getId(), a.getCode(), a.getTitle(), a.getDescription(),
                        a.getDaysClean(), awardedIds.contains(a.getId())))
                .toList();
    }

    public record AchievementView(Long id, String code, String title, String description,
                                  int daysClean, boolean awarded) {}
}
