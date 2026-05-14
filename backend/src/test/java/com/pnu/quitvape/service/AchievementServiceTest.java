package com.pnu.quitvape.service;

import com.pnu.quitvape.domain.Achievement;
import com.pnu.quitvape.domain.User;
import com.pnu.quitvape.domain.UserAchievement;
import com.pnu.quitvape.repository.AchievementRepository;
import com.pnu.quitvape.repository.UserAchievementRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AchievementServiceTest {

    @Mock StreakService streakService;
    @Mock AchievementRepository achievementRepository;
    @Mock UserAchievementRepository userAchievementRepository;
    @InjectMocks AchievementService achievementService;

    private final User user = User.builder().id(42L).build();

    @Test
    void awardsNothingWhenDaysAreZero() {
        when(streakService.computeStreak(any())).thenReturn(new StreakService.StreakInfo(0, 0));

        var awarded = achievementService.evaluateForUser(user);

        assertThat(awarded).isEmpty();
        verify(achievementRepository, never()).findUnawarded(any(), anyInt());
        verify(userAchievementRepository, never()).save(any());
    }

    @Test
    void usesMaxOfStreakAndDaysSinceQuit() {
        when(streakService.computeStreak(any())).thenReturn(new StreakService.StreakInfo(2, 30));
        when(achievementRepository.findUnawarded(eq(42L), eq(30))).thenReturn(List.of());

        achievementService.evaluateForUser(user);

        verify(achievementRepository).findUnawarded(42L, 30);
    }

    @Test
    void persistsEachUnawardedAchievement() {
        Achievement a = Achievement.builder().id(1L).code("DAY_1").daysClean(1).build();
        Achievement b = Achievement.builder().id(2L).code("WEEK_1").daysClean(7).build();
        when(streakService.computeStreak(any())).thenReturn(new StreakService.StreakInfo(10, 10));
        when(achievementRepository.findUnawarded(eq(42L), eq(10))).thenReturn(List.of(a, b));

        var awarded = achievementService.evaluateForUser(user);

        assertThat(awarded).containsExactly(a, b);
        ArgumentCaptor<UserAchievement> captor = ArgumentCaptor.forClass(UserAchievement.class);
        verify(userAchievementRepository, times(2)).save(captor.capture());
        assertThat(captor.getAllValues())
                .extracting(UserAchievement::getAchievement)
                .containsExactly(a, b);
    }
}
