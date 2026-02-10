package dev.wiji.pixelparty.controllers;

import dev.wiji.pixelparty.PixelParty;
import dev.wiji.pixelparty.redis.RedisStateManager;
import dev.wiji.pixelparty.sql.SQLTable;
import dev.wiji.pixelparty.sql.TableManager;
import org.bukkit.scheduler.BukkitRunnable;

import java.time.*;

public class LeaderboardResetChecker {
    private static final int RESET_LOCK_TTL = 60;

    public void start() {
        new BukkitRunnable() {
            @Override
            public void run() {
                checkResets();
            }
        }.runTaskTimerAsynchronously(PixelParty.INSTANCE, 0, 20 * 60);
    }

    private void checkResets() {
        long currentTime = System.currentTimeMillis();

        long weeklyReset = RedisStateManager.getInstance().getNextWeeklyReset();
        if (weeklyReset == -1 || currentTime > weeklyReset) performWeeklyReset();

        long monthlyReset = RedisStateManager.getInstance().getNextMonthlyReset();
        if (monthlyReset == -1 || currentTime > monthlyReset) performMonthlyReset();
    }

    private void performWeeklyReset() {
        // Try to acquire distributed lock (prevents duplicate resets across multiple lobbies)
        if (!RedisStateManager.getInstance().acquireResetLock("weekly", RESET_LOCK_TTL)) return;

        long nextReset = getNextWeekStartTimestamp();
        RedisStateManager.getInstance().setNextWeeklyReset(nextReset);

        SQLTable leaderboard = TableManager.getTable("LeaderboardDataWeekly");
        if (leaderboard != null) leaderboard.clear();
    }

    private void performMonthlyReset() {
        // Try to acquire distributed lock (prevents duplicate resets across multiple lobbies)
        if (!RedisStateManager.getInstance().acquireResetLock("monthly", RESET_LOCK_TTL)) return;

        long nextReset = getNextMonthStartTimestamp();
        RedisStateManager.getInstance().setNextMonthlyReset(nextReset);

        SQLTable leaderboard = TableManager.getTable("LeaderboardDataMonthly");
        if (leaderboard != null) leaderboard.clear();
    }

    public static long getNextWeekStartTimestamp() {
        LocalDate currentDate = LocalDate.now(ZoneOffset.UTC);
        LocalDate nextMonday = currentDate.with(DayOfWeek.MONDAY).plusWeeks(1);
        LocalDateTime startOfNextWeek = LocalDateTime.of(nextMonday, LocalTime.MIDNIGHT);

        return startOfNextWeek.toEpochSecond(ZoneOffset.UTC) * 1000;
    }

    public static long getNextMonthStartTimestamp() {
        LocalDate currentDate = LocalDate.now(ZoneOffset.UTC);
        LocalDate firstDayOfNextMonth = LocalDate.of(currentDate.getYear(), currentDate.getMonth().plus(1), 1);
        LocalDateTime startOfNextMonth = LocalDateTime.of(firstDayOfNextMonth, LocalTime.MIDNIGHT);

        return startOfNextMonth.toEpochSecond(ZoneOffset.UTC) * 1000;
    }
}