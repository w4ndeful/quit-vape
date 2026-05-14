package com.pnu.quitvape.repository;

import com.pnu.quitvape.domain.CheckIn;
import com.pnu.quitvape.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface CheckInRepository extends JpaRepository<CheckIn, Long> {

    Optional<CheckIn> findByUserAndCheckDate(User user, LocalDate checkDate);

    List<CheckIn> findByUserOrderByCheckDateDesc(User user);

    @Query("""
            SELECT c FROM CheckIn c
            WHERE c.user = :user
              AND c.checkDate BETWEEN :from AND :to
            ORDER BY c.checkDate
            """)
    List<CheckIn> findRange(@Param("user") User user,
                            @Param("from") LocalDate from,
                            @Param("to") LocalDate to);
}
