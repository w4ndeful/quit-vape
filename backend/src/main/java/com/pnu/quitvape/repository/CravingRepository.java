package com.pnu.quitvape.repository;

import com.pnu.quitvape.domain.Craving;
import com.pnu.quitvape.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;

public interface CravingRepository extends JpaRepository<Craving, Long> {

    List<Craving> findByUserAndOccurredAtBetweenOrderByOccurredAtDesc(
            User user, OffsetDateTime from, OffsetDateTime to);

    @Query("""
            SELECT CAST(c.occurredAt AS LocalDate) AS day,
                   COUNT(c)                       AS total,
                   SUM(CASE WHEN c.resisted THEN 1 ELSE 0 END) AS resisted
              FROM Craving c
             WHERE c.user = :user
               AND c.occurredAt >= :from
               AND c.occurredAt <  :to
             GROUP BY CAST(c.occurredAt AS LocalDate)
             ORDER BY CAST(c.occurredAt AS LocalDate)
            """)
    List<Object[]> aggregateDaily(@Param("user") User user,
                                  @Param("from") OffsetDateTime from,
                                  @Param("to") OffsetDateTime to);

    @Query("""
            SELECT c.trigger AS trigger,
                   COUNT(c)  AS total,
                   SUM(CASE WHEN c.resisted THEN 1 ELSE 0 END) AS resisted
              FROM Craving c
             WHERE c.user = :user
               AND c.occurredAt >= :from
             GROUP BY c.trigger
             ORDER BY COUNT(c) DESC
            """)
    List<Object[]> aggregateByTrigger(@Param("user") User user,
                                      @Param("from") OffsetDateTime from);
}
