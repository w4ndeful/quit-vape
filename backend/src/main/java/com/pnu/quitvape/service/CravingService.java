package com.pnu.quitvape.service;

import com.pnu.quitvape.domain.Craving;
import com.pnu.quitvape.domain.User;
import com.pnu.quitvape.repository.CravingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CravingService {

    private final CravingRepository cravingRepository;

    @Transactional
    public Craving log(User user, OffsetDateTime occurredAt, short intensity,
                       Craving.Trigger trigger, String note, boolean resisted) {
        Craving c = Craving.builder()
                .user(user)
                .occurredAt(occurredAt == null ? OffsetDateTime.now() : occurredAt)
                .intensity(intensity)
                .trigger(trigger)
                .note(note)
                .resisted(resisted)
                .build();
        return cravingRepository.save(c);
    }

    @Transactional(readOnly = true)
    public List<Craving> recent(User user, int days) {
        OffsetDateTime to = OffsetDateTime.now();
        OffsetDateTime from = to.minusDays(days);
        return cravingRepository.findByUserAndOccurredAtBetweenOrderByOccurredAtDesc(user, from, to);
    }

    @Transactional(readOnly = true)
    public List<TriggerCount> byTrigger(User user, int days) {
        OffsetDateTime from = OffsetDateTime.now().minusDays(days);
        return cravingRepository.aggregateByTrigger(user, from).stream()
                .map(row -> new TriggerCount(
                        (Craving.Trigger) row[0],
                        ((Number) row[1]).longValue(),
                        ((Number) row[2]).longValue()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<DailyCount> daily(User user, int days) {
        LocalDate today = LocalDate.now();
        OffsetDateTime from = today.minusDays(days - 1L).atStartOfDay().atOffset(ZoneOffset.UTC);
        OffsetDateTime to = today.plusDays(1).atStartOfDay().atOffset(ZoneOffset.UTC);
        List<Object[]> rows = cravingRepository.aggregateDaily(user, from, to);

        List<DailyCount> result = new ArrayList<>(days);
        int rowIdx = 0;
        for (int i = 0; i < days; i++) {
            LocalDate day = today.minusDays(days - 1L - i);
            long total = 0, resisted = 0;
            if (rowIdx < rows.size()) {
                Object[] row = rows.get(rowIdx);
                LocalDate rowDay = (LocalDate) row[0];
                if (rowDay.equals(day)) {
                    total = ((Number) row[1]).longValue();
                    resisted = ((Number) row[2]).longValue();
                    rowIdx++;
                }
            }
            result.add(new DailyCount(day, total, resisted));
        }
        return result;
    }

    public record DailyCount(LocalDate date, long cravings, long resisted) {}
    public record TriggerCount(Craving.Trigger trigger, long total, long resisted) {}
}
