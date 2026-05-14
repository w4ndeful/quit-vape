package com.pnu.quitvape.repository;

import com.pnu.quitvape.domain.Achievement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface AchievementRepository extends JpaRepository<Achievement, Long> {

    List<Achievement> findAllByOrderByDaysCleanAsc();

    @Query("""
            SELECT a FROM Achievement a
             WHERE a.daysClean <= :days
               AND a.id NOT IN (
                   SELECT ua.achievement.id FROM UserAchievement ua
                    WHERE ua.user.id = :userId)
            """)
    List<Achievement> findUnawarded(@Param("userId") Long userId,
                                    @Param("days") int days);
}
