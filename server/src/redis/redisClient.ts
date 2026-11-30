import { Redis } from 'ioredis';
import { config } from '../config.js';
import type { UserStatsDto } from '../db/postgres.js';

export const redis = new Redis(config.redisUrl, {
  maxRetriesPerRequest: 3,
  enableReadyCheck: true,
});

export const redisSub = new Redis(config.redisUrl, {
  maxRetriesPerRequest: 3,
  enableReadyCheck: true,
});

const KEY_LEADERBOARD_ELO = 'leaderboard:elo';
const KEY_LEADERBOARD_WEEKLY = 'leaderboard:weekly';
const KEY_PRESENCE_HASH = 'presence:online';
const PROFILE_CACHE_TTL_SEC = 120;

export async function pingRedis(): Promise<{ ok: boolean; latencyMs: number }> {
  const start = Date.now();
  try {
    await redis.ping();
    return { ok: true, latencyMs: Date.now() - start };
  } catch {
    return { ok: false, latencyMs: -1 };
  }
}

export async function updateLeaderboardScore(
  userId: string,
  username: string,
  displayName: string,
  eloRating: number,
  weeklyScoreDelta: number
): Promise<void> {
  const member = JSON.stringify({ userId, username, displayName });
  const pipeline = redis.pipeline();
  pipeline.zadd(KEY_LEADERBOARD_ELO, eloRating, member);
  if (weeklyScoreDelta > 0) {
    pipeline.zincrby(KEY_LEADERBOARD_WEEKLY, weeklyScoreDelta, member);
  }
  await pipeline.exec();
}

export async function getLeaderboard(
  type: 'elo' | 'weekly',
  limit = 50
): Promise<Array<{ rank: number; userId: string; username: string; displayName: string; score: number }>> {
  const key = type === 'weekly' ? KEY_LEADERBOARD_WEEKLY : KEY_LEADERBOARD_ELO;
  const raw = await redis.zrevrange(key, 0, limit - 1, 'WITHSCORES');
  const results: Array<{
    rank: number;
    userId: string;
    username: string;
    displayName: string;
    score: number;
  }> = [];

  for (let i = 0; i < raw.length; i += 2) {
    try {
      const parsed = JSON.parse(raw[i]) as {
        userId: string;
        username: string;
        displayName: string;
      };
      results.push({
        rank: results.length + 1,
        userId: parsed.userId,
        username: parsed.username,
        displayName: parsed.displayName,
        score: Number(raw[i + 1]),
      });
    } catch {
      // Ignore malformed legacy entry
    }
  }
  return results;
}

export async function cacheUserProfile(stats: UserStatsDto): Promise<void> {
  await redis.setex(
    `cache:profile:${stats.userId}`,
    PROFILE_CACHE_TTL_SEC,
    JSON.stringify(stats)
  );
}

export async function getCachedUserProfile(userId: string): Promise<UserStatsDto | null> {
  const raw = await redis.get(`cache:profile:${userId}`);
  if (!raw) return null;
  try {
    return JSON.parse(raw) as UserStatsDto;
  } catch {
    return null;
  }
}

export async function invalidateUserProfile(userId: string): Promise<void> {
  await redis.del(`cache:profile:${userId}`);
}

export async function markUserOnline(userId: string, username: string): Promise<void> {
  const payload = JSON.stringify({
    username,
    instanceId: config.instanceId,
    ts: Date.now(),
  });
  await redis.hset(KEY_PRESENCE_HASH, userId, payload);
}

export async function markUserOffline(userId: string): Promise<void> {
  await redis.hdel(KEY_PRESENCE_HASH, userId);
}

export async function getOnlineCount(): Promise<number> {
  return redis.hlen(KEY_PRESENCE_HASH);
}

export async function isUserOnline(userId: string): Promise<boolean> {
  const val = await redis.hget(KEY_PRESENCE_HASH, userId);
  if (!val) return false;
  try {
    const parsed = JSON.parse(val) as { ts: number };
    return Date.now() - parsed.ts < 90_000;
  } catch {
    return false;
  }
}

export async function checkRateLimit(identifier: string, limitPerMin: number): Promise<boolean> {
  const key = `ratelimit:${identifier}:${Math.floor(Date.now() / 60_000)}`;
  const count = await redis.incr(key);
  if (count === 1) {
    await redis.expire(key, 65);
  }
  return count <= limitPerMin;
}

export async function publishRealtimeEvent(channel: string, event: unknown): Promise<void> {
  await redis.publish(channel, JSON.stringify(event));
}
