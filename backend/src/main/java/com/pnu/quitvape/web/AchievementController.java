package com.pnu.quitvape.web;

import com.pnu.quitvape.domain.User;
import com.pnu.quitvape.service.AchievementService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/achievements")
@RequiredArgsConstructor
public class AchievementController {

    private final AchievementService achievementService;

    @GetMapping
    public List<AchievementService.AchievementView> list(@AuthenticationPrincipal User user) {
        return achievementService.listForUser(user);
    }
}
