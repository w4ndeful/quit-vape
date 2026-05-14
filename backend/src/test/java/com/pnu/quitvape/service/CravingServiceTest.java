package com.pnu.quitvape.service;

import com.pnu.quitvape.domain.Craving;
import com.pnu.quitvape.domain.User;
import com.pnu.quitvape.repository.CravingRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CravingServiceTest {

    @Mock CravingRepository cravingRepository;
    @InjectMocks CravingService cravingService;

    private final User user = User.builder().id(1L).build();

    @Test
    void logFillsOccurredAtIfMissing() {
        when(cravingRepository.save(any(Craving.class))).thenAnswer(inv -> inv.getArgument(0));

        cravingService.log(user, null, (short) 5, Craving.Trigger.STRESS, "n", true);

        ArgumentCaptor<Craving> captor = ArgumentCaptor.forClass(Craving.class);
        verify(cravingRepository).save(captor.capture());
        assertThat(captor.getValue().getOccurredAt()).isNotNull();
        assertThat(captor.getValue().getIntensity()).isEqualTo((short) 5);
        assertThat(captor.getValue().isResisted()).isTrue();
    }

    @Test
    void dailyZeroFillsDaysWithoutRows() {
        when(cravingRepository.aggregateDaily(any(), any(), any())).thenReturn(List.of());

        List<CravingService.DailyCount> result = cravingService.daily(user, 7);

        assertThat(result).hasSize(7);
        assertThat(result).allMatch(d -> d.cravings() == 0 && d.resisted() == 0);
        assertThat(result.get(result.size() - 1).date()).isEqualTo(LocalDate.now());
    }

    @Test
    void dailyMergesRowsIntoCorrectDays() {
        LocalDate today = LocalDate.now();
        when(cravingRepository.aggregateDaily(any(), any(), any())).thenReturn(List.of(
                new Object[]{today.minusDays(2), 3L, 2L},
                new Object[]{today,              5L, 4L}));

        List<CravingService.DailyCount> result = cravingService.daily(user, 5);

        assertThat(result).hasSize(5);
        assertThat(result.get(2).cravings()).isEqualTo(3);
        assertThat(result.get(2).resisted()).isEqualTo(2);
        assertThat(result.get(4).cravings()).isEqualTo(5);
        assertThat(result.get(4).resisted()).isEqualTo(4);
        assertThat(result.get(0).cravings()).isZero();
    }

    @Test
    void byTriggerMapsRowsToTypedCounts() {
        when(cravingRepository.aggregateByTrigger(any(), any())).thenReturn(List.of(
                new Object[]{Craving.Trigger.STRESS,  10L, 8L},
                new Object[]{Craving.Trigger.BOREDOM,  4L, 3L}));

        List<CravingService.TriggerCount> result = cravingService.byTrigger(user, 30);

        assertThat(result).hasSize(2);
        assertThat(result.get(0).trigger()).isEqualTo(Craving.Trigger.STRESS);
        assertThat(result.get(0).total()).isEqualTo(10);
        assertThat(result.get(0).resisted()).isEqualTo(8);
    }
}
