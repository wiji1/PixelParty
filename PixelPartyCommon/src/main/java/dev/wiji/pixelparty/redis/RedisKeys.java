package dev.wiji.pixelparty.redis;

import java.util.UUID;

public class RedisKeys {

    private static final String PREFIX = "pixelparty";

    public static String rankedLocks() {
        return String.format("%s:ranked:locks", PREFIX);
    }

    public static String queueCooldown(UUID playerUuid) {
        return String.format("%s:queue:cooldown:%s", PREFIX, playerUuid.toString());
    }

    public static String practiceOwnership(String instanceId) {
        return String.format("%s:practice:ownership:%s", PREFIX, instanceId);
    }

    public static String practiceOwnershipPattern() {
        return String.format("%s:practice:ownership:*", PREFIX);
    }

    public static String practiceSettings(String instanceId) {
        return String.format("%s:practice:settings:%s", PREFIX, instanceId);
    }

    public static String leaderboardResetWeekly() {
        return String.format("%s:leaderboard:reset:weekly", PREFIX);
    }

    public static String leaderboardResetMonthly() {
        return String.format("%s:leaderboard:reset:monthly", PREFIX);
    }

    public static String leaderboardResetLock(String resetType) {
        return String.format("%s:leaderboard:lock:%s", PREFIX, resetType);
    }
}
