import type { FastifyInstance, FastifyReply, FastifyRequest } from 'fastify';
import { config } from '../config.js';
import {
  calculateEloDelta,
  hashPassword,
  signJwt,
  verifyJwt,
  verifyPassword,
  type JwtPayload,
} from '../auth/jwt.js';
import {
  acceptFriendRequest,
  createFriendRequest,
  createUser,
  findUserByUsername,
  getChatHistory,
  getFriendsForUser,
  getTopLeaderboardFromPg,
  getUserStatsById,
  getUserStatsByUsername,
  pingPostgres,
  recordMatchResult,
  removeFriendship,
} from '../db/postgres.js';
import {
  cacheUserProfile,
  checkRateLimit,
  getCachedUserProfile,
  getLeaderboard,
  getOnlineCount,
  invalidateUserProfile,
  isUserOnline,
  pingRedis,
  updateLeaderboardScore,
} from '../redis/redisClient.js';

declare module 'fastify' {
  interface FastifyRequest {
    authUser?: JwtPayload;
  }
}

async function requireAuth(request: FastifyRequest, reply: FastifyReply) {
  const header = request.headers.authorization;
  if (!header?.startsWith('Bearer ')) {
    return reply.code(401).send({ error: 'Kimlik doğrulama gerekli' });
  }
  const token = header.slice(7);
  const payload = verifyJwt(token);
  if (!payload) {
    return reply.code(401).send({ error: 'Geçersiz veya süresi dolmuş oturum' });
  }
  request.authUser = payload;
}

export async function registerApiRoutes(app: FastifyInstance) {
  app.addHook('onRequest', async (request, reply) => {
    if (!request.url.startsWith('/api/')) return;
    try {
      const allowed = await checkRateLimit(request.ip, config.rateLimitMaxPerMinute);
      if (!allowed) {
        return reply.code(429).send({ error: 'Çok fazla istek gönderildi, lütfen bekleyin' });
      }
    } catch {
      // Allow static/API fallback if Redis is temporarily unavailable
    }
  });

  app.get('/health', async () => {
    const [pg, rd] = await Promise.all([pingPostgres(), pingRedis()]);
    return {
      status: pg.ok && rd.ok ? 'ok' : 'degraded',
      instanceId: config.instanceId,
      postgres: pg,
      redis: rd,
      timestamp: new Date().toISOString(),
    };
  });

  app.get('/api/v1/system/metrics', async () => {
    const [pg, rd, onlinePlayers] = await Promise.all([
      pingPostgres(),
      pingRedis(),
      getOnlineCount(),
    ]);
    return {
      instanceId: config.instanceId,
      postgresOk: pg.ok,
      postgresLatencyMs: pg.latencyMs,
      redisOk: rd.ok,
      redisLatencyMs: rd.latencyMs,
      onlinePlayers,
      uptimeSec: Math.floor(process.uptime()),
    };
  });

  app.post('/api/v1/auth/register', async (request, reply) => {
    const body = request.body as {
      username?: string;
      displayName?: string;
      password?: string;
    };
    const username = body?.username?.trim() ?? '';
    const displayName = body?.displayName?.trim() || username;
    const password = body?.password ?? '';

    if (username.length < 3 || password.length < 6) {
      return reply
        .code(400)
        .send({ error: 'Kullanıcı adı en az 3, şifre en az 6 karakter olmalıdır' });
    }

    const existing = await findUserByUsername(username);
    if (existing) {
      return reply.code(409).send({ error: 'Bu kullanıcı adı zaten kayıtlı' });
    }

    const user = await createUser(username, displayName, hashPassword(password));
    await updateLeaderboardScore(user.id, user.username, user.display_name, user.elo_rating, 0);

    const token = signJwt({
      sub: user.id,
      username: user.username,
      displayName: user.display_name,
    });

    return reply.code(201).send({
      token,
      user: {
        id: user.id,
        username: user.username,
        displayName: user.display_name,
        eloRating: user.elo_rating,
        level: user.level,
      },
    });
  });

  app.post('/api/v1/auth/login', async (request, reply) => {
    const body = request.body as { username?: string; password?: string };
    const username = body?.username?.trim() ?? '';
    const password = body?.password ?? '';

    const user = await findUserByUsername(username);
    if (!user || !verifyPassword(password, user.password_hash)) {
      return reply.code(401).send({ error: 'Kullanıcı adı veya şifre hatalı' });
    }

    const token = signJwt({
      sub: user.id,
      username: user.username,
      displayName: user.display_name,
    });

    return {
      token,
      user: {
        id: user.id,
        username: user.username,
        displayName: user.display_name,
        eloRating: user.elo_rating,
        level: user.level,
      },
    };
  });

  app.get('/api/v1/leaderboard', async (request) => {
    const query = request.query as { type?: string; limit?: string };
    const type = query.type === 'weekly' ? 'weekly' : 'elo';
    const limit = Math.min(Math.max(Number(query.limit ?? 50), 1), 100);

    let entries = await getLeaderboard(type, limit);
    if (entries.length === 0) {
      const pgRows = await getTopLeaderboardFromPg(limit);
      entries = pgRows.map((row, idx) => ({
        rank: idx + 1,
        userId: row.id,
        username: row.username,
        displayName: row.display_name,
        score: Number(type === 'weekly' ? row.total_score : row.elo_rating),
      }));
    }

    return { type, entries };
  });

  app.get(
    '/api/v1/users/me/stats',
    { preHandler: requireAuth },
    async (request, reply) => {
      const userId = request.authUser!.sub;
      const cached = await getCachedUserProfile(userId);
      if (cached) return { source: 'redis_cache', stats: cached };

      const stats = await getUserStatsById(userId);
      if (!stats) return reply.code(404).send({ error: 'Kullanıcı bulunamadı' });

      await cacheUserProfile(stats);
      return { source: 'postgres', stats };
    }
  );

  app.get('/api/v1/users/:username/stats', async (request, reply) => {
    const { username } = request.params as { username: string };
    const stats = await getUserStatsByUsername(username);
    if (!stats) return reply.code(404).send({ error: 'Oyuncu bulunamadı' });
    return { stats };
  });

  app.post(
    '/api/v1/matches/submit',
    { preHandler: requireAuth },
    async (request, reply) => {
      const userId = request.authUser!.sub;
      const body = request.body as {
        gameType?: string;
        mode?: string;
        score?: number;
        won?: boolean;
        draw?: boolean;
        durationSec?: number;
        accuracy?: number;
        opponentElo?: number;
      };

      const currentStats = await getUserStatsById(userId);
      if (!currentStats) return reply.code(404).send({ error: 'Kullanıcı bulunamadı' });

      const won = Boolean(body.won);
      const draw = Boolean(body.draw);
      const outcome: 1 | 0.5 | 0 = won ? 1 : draw ? 0.5 : 0;
      const eloDelta = calculateEloDelta(
        currentStats.eloRating,
        body.opponentElo ?? 1000,
        outcome
      );

      const updated = await recordMatchResult({
        userId,
        gameType: body.gameType ?? 'kelime_duellosu',
        mode: body.mode ?? 'ranked',
        score: Math.max(0, Number(body.score ?? 0)),
        won,
        draw,
        durationSec: Math.max(1, Number(body.durationSec ?? 60)),
        accuracy: Math.min(100, Math.max(0, Number(body.accuracy ?? 100))),
        eloDelta,
      });

      if (updated) {
        await Promise.all([
          invalidateUserProfile(userId),
          updateLeaderboardScore(
            updated.userId,
            updated.username,
            updated.displayName,
            updated.eloRating,
            Math.max(0, Number(body.score ?? 0))
          ),
        ]);
      }

      return { eloDelta, stats: updated };
    }
  );

  app.get('/api/v1/friends', { preHandler: requireAuth }, async (request) => {
    const userId = request.authUser!.sub;
    const rows = await getFriendsForUser(userId);
    const enriched = await Promise.all(
      rows.map(async (r) => ({
        friendshipId: r.friendship_id,
        status: r.status,
        incoming: r.addressee_id === userId && r.status === 'pending',
        friendId: r.friend_id,
        username: r.username,
        displayName: r.display_name,
        eloRating: Number(r.elo_rating),
        level: Number(r.level),
        online: await isUserOnline(r.friend_id),
      }))
    );
    return { friends: enriched };
  });

  app.post(
    '/api/v1/friends/request',
    { preHandler: requireAuth },
    async (request, reply) => {
      const userId = request.authUser!.sub;
      const body = request.body as { username?: string };
      const username = body?.username?.trim() ?? '';
      if (!username) {
        return reply.code(400).send({ error: 'Kullanıcı adı gerekli' });
      }

      const result = await createFriendRequest(userId, username);
      if ('error' in result) {
        if (result.error === 'NOT_FOUND') {
          return reply.code(404).send({ error: 'Oyuncu bulunamadı' });
        }
        if (result.error === 'SELF_REQUEST') {
          return reply.code(400).send({ error: 'Kendinize arkadaşlık isteği gönderemezsiniz' });
        }
        return reply.code(409).send({ error: 'Arkadaşlık kaydı zaten mevcut' });
      }

      return reply.code(201).send(result);
    }
  );

  app.post(
    '/api/v1/friends/:id/accept',
    { preHandler: requireAuth },
    async (request, reply) => {
      const { id } = request.params as { id: string };
      const accepted = await acceptFriendRequest(id, request.authUser!.sub);
      if (!accepted) {
        return reply.code(404).send({ error: 'Bekleyen istek bulunamadı' });
      }
      return accepted;
    }
  );

  app.delete(
    '/api/v1/friends/:id',
    { preHandler: requireAuth },
    async (request, reply) => {
      const { id } = request.params as { id: string };
      const removed = await removeFriendship(id, request.authUser!.sub);
      if (!removed) {
        return reply.code(404).send({ error: 'Arkadaşlık kaydı bulunamadı' });
      }
      return { removed: true };
    }
  );

  app.get('/api/v1/chat/history', async (request) => {
    const query = request.query as { channel?: string; limit?: string };
    const channel = query.channel?.trim() || 'global';
    const limit = Math.min(Math.max(Number(query.limit ?? 50), 1), 100);
    const messages = await getChatHistory(channel, limit);
    return { channel, messages };
  });
}
