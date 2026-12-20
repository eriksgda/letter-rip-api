package com.eriksgda.letterrip.configuration;

import com.eriksgda.letterrip.services.AchievementService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class AchievementBackfillRunner implements ApplicationRunner {

    private final AchievementService achievementService;

    public AchievementBackfillRunner(AchievementService achievementService) {
        this.achievementService = achievementService;
    }

    @Override
    public void run(ApplicationArguments args) {
        this.achievementService.backfillMissingCounters();
    }
}
