package dev.wiji.pixelparty.redis;

import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.JedisPoolConfig;
import redis.clients.jedis.params.ScanParams;
import redis.clients.jedis.resps.ScanResult;
import redis.clients.jedis.params.SetParams;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class RedisStateManager {
    private static RedisStateManager instance;
    private final JedisPool jedisPool;

    private static final int RANKED_LOCKS_TTL = 1800;
    private static final int QUEUE_COOLDOWN_TTL = 5;

    private RedisStateManager(String redisHost, int redisPort) {
        JedisPoolConfig poolConfig = new JedisPoolConfig();
        poolConfig.setMaxTotal(20);
        poolConfig.setMaxIdle(10);
        poolConfig.setMinIdle(2);
        poolConfig.setTestOnBorrow(true);
        poolConfig.setTestOnReturn(true);
        poolConfig.setTestWhileIdle(true);

        this.jedisPool = new JedisPool(poolConfig, redisHost, redisPort);
    }

    public static void init() {
        init("redis-service", 6379);
    }

    public static void init(String redisHost, int redisPort) {
        if (instance == null) instance = new RedisStateManager(redisHost, redisPort);
    }

    public static RedisStateManager getInstance() {
        if (instance == null) throw new IllegalStateException("RedisStateManager not initialized!");

        return instance;
    }

    public void lockPlayer(UUID playerUuid) {
        String key = RedisKeys.rankedLocks();
        try (Jedis jedis = jedisPool.getResource()) {
            jedis.sadd(key, playerUuid.toString());
            jedis.expire(key, RANKED_LOCKS_TTL);
        }
    }

    public void unlockPlayer(UUID playerUuid) {
        String key = RedisKeys.rankedLocks();
        try (Jedis jedis = jedisPool.getResource()) {
            jedis.srem(key, playerUuid.toString());
        }
    }

    public boolean isPlayerLocked(UUID playerUuid) {
        String key = RedisKeys.rankedLocks();
        try (Jedis jedis = jedisPool.getResource()) {
            return jedis.sismember(key, playerUuid.toString());
        }
    }

    public boolean isOnQueueCooldown(UUID playerUuid) {
        String key = RedisKeys.queueCooldown(playerUuid);
        try (Jedis jedis = jedisPool.getResource()) {
            return jedis.exists(key);
        }
    }

    public void setQueueCooldown(UUID playerUuid) {
        String key = RedisKeys.queueCooldown(playerUuid);
        try (Jedis jedis = jedisPool.getResource()) {
            jedis.setex(key, QUEUE_COOLDOWN_TTL, String.valueOf(System.currentTimeMillis()));
        }
    }

    public void setPracticeOwner(String instanceId, UUID owner) {
        String key = RedisKeys.practiceOwnership(instanceId);
        try (Jedis jedis = jedisPool.getResource()) {
            if (owner == null) {
                jedis.del(key);
                return;
            }

            String result = jedis.set(key, owner.toString(), SetParams.setParams().nx());
            if (result == null) jedis.set(key, owner.toString());
        }
    }

    public Map<String, UUID> getAllPracticeOwners() {
        Map<String, UUID> owners = new HashMap<>();
        String pattern = RedisKeys.practiceOwnershipPattern();

        try (Jedis jedis = jedisPool.getResource()) {
            String cursor = "0";
            ScanParams scanParams = new ScanParams().match(pattern).count(100);

            do {
                ScanResult<String> scanResult = jedis.scan(cursor, scanParams);
                cursor = scanResult.getCursor();

                for (String key : scanResult.getResult()) {
                    String value = jedis.get(key);
                    if (value == null) continue;

                    String instanceId = key.substring(key.lastIndexOf(':') + 1);
                    owners.put(instanceId, UUID.fromString(value));
                }
            } while (!cursor.equals("0"));
        }

        return owners;
    }

    public void setPracticeSettings(String instanceId, String settingsJson) {
        String key = RedisKeys.practiceSettings(instanceId);
        try (Jedis jedis = jedisPool.getResource()) {
            jedis.set(key, settingsJson);
        }
    }

    public String getPracticeSettings(String instanceId) {
        String key = RedisKeys.practiceSettings(instanceId);
        try (Jedis jedis = jedisPool.getResource()) {
            return jedis.get(key);
        }
    }

    public void clearPracticeSettings(String instanceId) {
        String key = RedisKeys.practiceSettings(instanceId);
        try (Jedis jedis = jedisPool.getResource()) {
            jedis.del(key);
        }
    }

    public void setNextWeeklyReset(long timestamp) {
        String key = RedisKeys.leaderboardResetWeekly();
        try (Jedis jedis = jedisPool.getResource()) {
            jedis.set(key, String.valueOf(timestamp));
        }
    }

    public long getNextWeeklyReset() {
        String key = RedisKeys.leaderboardResetWeekly();
        try (Jedis jedis = jedisPool.getResource()) {
            String value = jedis.get(key);
            if (value == null) return -1;
            return Long.parseLong(value);
        }
    }

    public void setNextMonthlyReset(long timestamp) {
        String key = RedisKeys.leaderboardResetMonthly();
        try (Jedis jedis = jedisPool.getResource()) {
            jedis.set(key, String.valueOf(timestamp));
        }
    }

    public long getNextMonthlyReset() {
        String key = RedisKeys.leaderboardResetMonthly();
        try (Jedis jedis = jedisPool.getResource()) {
            String value = jedis.get(key);
            if (value == null) return -1;
            return Long.parseLong(value);
        }
    }

    public boolean acquireResetLock(String resetType, int ttlSeconds) {
        String key = RedisKeys.leaderboardResetLock(resetType);
        try (Jedis jedis = jedisPool.getResource()) {
            String result = jedis.set(key, String.valueOf(System.currentTimeMillis()),
                    SetParams.setParams().nx().ex(ttlSeconds));
            return "OK".equals(result);
        }
    }

    public void close() {
        if (jedisPool != null && !jedisPool.isClosed()) jedisPool.close();
    }
}
