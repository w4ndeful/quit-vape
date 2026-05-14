package com.pnu.quitvape.service;

import com.pnu.quitvape.domain.CheckIn;
import com.pnu.quitvape.domain.User;
import com.pnu.quitvape.repository.CheckInRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StreakServiceTest {

    @Mock CheckInRepository checkInRepository;
    @InjectMocks StreakService streakService;

    private final User user = User.builder().id(1L).email("u@x").build();
    private final LocalDate today = LocalDate.now();

    @Test
    void streakIsZeroWhenNoCheckInForToday() {
        when(checkInRepository.findByUserOrderByCheckDateDesc(any())).thenReturn(List.of(
                checkIn(today.minusDays(1), CheckIn.Status.CLEAN)));

        var info = streakService.computeStreak(user);

        assertThat(info.currentStreak()).isZero();
    }

    @Test
    void streakCountsConsecutiveCleanDaysIncludingToday() {
        when(checkInRepository.findByUserOrderByCheckDateDesc(any())).thenReturn(List.of(
                checkIn(today,                  CheckIn.Status.CLEAN),
                checkIn(today.minusDays(1),     CheckIn.Status.CLEAN),
                checkIn(today.minusDays(2),     CheckIn.Status.CLEAN)));

        var info = streakService.computeStreak(user);

        assertThat(info.currentStreak()).isEqualTo(3);
    }

    @Test
    void streakStopsAtFirstNonCleanDay() {
        when(checkInRepository.findByUserOrderByCheckDateDesc(any())).thenReturn(List.of(
                checkIn(today,              CheckIn.Status.CLEAN),
                checkIn(today.minusDays(1), CheckIn.Status.SLIPPED),
                checkIn(today.minusDays(2), CheckIn.Status.CLEAN)));

        var info = streakService.computeStreak(user);

        assertThat(info.currentStreak()).isEqualTo(1);
    }

    @Test
    void streakStopsOnDayGap() {
        when(checkInRepository.findByUserOrderByCheckDateDesc(any())).thenReturn(List.of(
                checkIn(today,              CheckIn.Status.CLEAN),
                checkIn(today.minusDays(2), CheckIn.Status.CLEAN)));

        var info = streakService.computeStreak(user);

        assertThat(info.currentStreak()).isEqualTo(1);
    }

    @Test
    void daysSinceQuitIsZeroWhenQuitDateNull() {
        when(checkInRepository.findByUserOrderByCheckDateDesc(any())).thenReturn(List.of());

        var info = streakService.computeStreak(user);

        assertThat(info.daysSinceQuit()).isZero();
    }

    @Test
    void daysSinceQuitIsCalendarDelta() {
        User withQuit = User.builder().id(1L).quitDate(today.minusDays(10)).build();
        when(checkInRepository.findByUserOrderByCheckDateDesc(any())).thenReturn(List.of());

        var info = streakService.computeStreak(withQuit);

        assertThat(info.daysSinceQuit()).isEqualTo(10);
    }

    private CheckIn checkIn(LocalDate date, CheckIn.Status status) {
        return CheckIn.builder().checkDate(date).status(status).build();
    }
}
