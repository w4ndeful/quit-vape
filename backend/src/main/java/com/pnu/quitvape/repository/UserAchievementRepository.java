package com.pnu.quitvape.repository;

import com.pnu.quitvape.domain.User;
import com.pnu.quitvape.domain.UserAchievement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UserAchievementRepository extends JpaRepository<UserAchievement, UserAchievement.PK> {

    List<UserAchievement> findByUserOrderByAwardedAtDesc(User user);
}
