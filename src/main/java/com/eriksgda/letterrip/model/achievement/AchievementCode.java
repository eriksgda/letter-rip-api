package com.eriksgda.letterrip.model.achievement;

import lombok.Getter;

@Getter
public enum AchievementCode {

    FIRST_WIN(AchievementMetric.WINS, 1),
    FIRST_TRY_WIN(AchievementMetric.FIRST_TRY_WINS, 1),
    STREAK_7(AchievementMetric.LONGEST_STREAK, 7),
    STREAK_30(AchievementMetric.LONGEST_STREAK, 30),
    ALL_LENGTHS_3_12(AchievementMetric.DISTINCT_WIN_LENGTHS, 10),
    LONG_WORD_12(AchievementMetric.MAX_WORD_LENGTH_WON, 12),
    WINS_100(AchievementMetric.WINS, 100),
    GAMES_500(AchievementMetric.GAMES, 500),
    DAILIES_100(AchievementMetric.DAILIES, 100);

    private final AchievementMetric metric;
    private final long target;

    AchievementCode(AchievementMetric metric, long target) {
        this.metric = metric;
        this.target = target;
    }
}
