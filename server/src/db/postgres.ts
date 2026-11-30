import { Pool } from 'pg';
import { config } from '../config.js';

export const pgPool = new Pool({
  connectionString: config.databaseUrl,
  max: 20,
  idleTimeoutMillis: 30_000,
  connectionTimeoutMillis: 5_000,
});

export interface UserRecord {
  id: string;
  username: string;
  display_name: string;
  password_hash: string;
  avatar_key: string;
  elo_rating: number;
  level: number;
  xp: number;
}

export interface UserStatsDto {
  userId: string;
  username: string;
  displayName: string;
  eloRating: number;
  level: number;
  xp: number;
  totalMatches: number;
  wins: number;
  losses: number;
  draws: number;
  winStreak: number;
  bestWinStreak: number;
  totalScore: number;
  fastestWinSec: number | null;
  avgAccuracy: number;
}

export async function pingPostgres(): Promise<{ ok: boolean; latencyMs: number }> {
  const start = Date.now();
  try {
    await pgPool.query('SELECT 1');
    return { ok: true, latencyMs: Date.now() - start };
  } catch {
    return { ok: false, latencyMs: -1 };
  }
}

export async function createUser(
  username: string,
  displayName: string,
  passwordHash: string
): Promise<UserRecord> {
  const client = await pgPool.connect();
  try {
    await client.query('BEGIN');
    const userRes = await client.query<UserRecord>(
      `INSERT INTO users (username, display_name, password_hash)
       VALUES ($1, $2, $3)
       RETURNING id, username, display_name, password_hash, avatar_key, elo_rating, level, xp`,
      [username.toLowerCase(), displayName, passwordHash]
    );
    const user = userRes.rows[0];
    await client.query(`INSERT INTO user_stats (user_id) VALUES ($1)`, [user.id]);
    await client.query('COMMIT');
    return user;
  } catch (err) {
    await client.query('ROLLBACK');
    throw err;
  } finally {
    client.release();
  }
}

export async function findUserByUsername(username: string): Promise<UserRecord | null> {
  const res = await pgPool.query<UserRecord>(
    `SELECT id, username, display_name, password_hash, avatar_key, elo_rating, level, xp
     FROM users WHERE username = $1`,
    [username.toLowerCase()]
  );
  return res.rows[0] ?? null;
}

export async function getUserStatsById(userId: string): Promise<UserStatsDto | null> {
  const res = await pgPool.query(
    `SELECT u.id, u.username, u.display_name, u.elo_rating, u.level, u.xp,
            s.total_matches, s.wins, s.losses, s.draws, s.win_streak,
            s.best_win_streak, s.total_score, s.fastest_win_sec, s.avg_accuracy
     FROM users u
     JOIN user_stats s ON s.user_id = u.id
     WHERE u.id = $1`,
    [userId]
  );
  const row = res.rows[0];
  if (!row) return null;
  return {
    userId: row.id,
    username: row.username,
    displayName: row.display_name,
    eloRating: Number(row.elo_rating),
    level: Number(row.level),
    xp: Number(row.xp),
    totalMatches: Number(row.total_matches),
    wins: Number(row.wins),
    losses: Number(row.losses),
    draws: Number(row.draws),
    winStreak: Number(row.win_streak),
    bestWinStreak: Number(row.best_win_streak),
    totalScore: Number(row.total_score),
    fastestWinSec: row.fastest_win_sec !== null ? Number(row.fastest_win_sec) : null,
    avgAccuracy: Number(row.avg_accuracy),
  };
}

export async function getUserStatsByUsername(username: string): Promise<UserStatsDto | null> {
  const user = await findUserByUsername(username);
  if (!user) return null;
  return getUserStatsById(user.id);
}

export async function recordMatchResult(params: {
  userId: string;
  gameType: string;
  mode: string;
  score: number;
  won: boolean;
  draw: boolean;
  durationSec: number;
  accuracy: number;
  eloDelta: number;
}): Promise<UserStatsDto | null> {
  const client = await pgPool.connect();
  try {
    await client.query('BEGIN');
    const matchRes = await client.query<{ id: string }>(
      `INSERT INTO matches (game_type, mode, status, winner_id, duration_sec)
       VALUES ($1, $2, 'finished', $3, $4)
       RETURNING id`,
      [
        params.gameType,
        params.mode,
        params.won ? params.userId : null,
        params.durationSec,
      ]
    );
    const matchId = matchRes.rows[0].id;

    await client.query(
      `INSERT INTO match_players (match_id, user_id, score, elo_delta, accuracy)
       VALUES ($1, $2, $3, $4, $5)`,
      [matchId, params.userId, params.score, params.eloDelta, params.accuracy]
    );

    const xpGain = params.won ? 45 : params.draw ? 25 : 15;
    await client.query(
      `UPDATE users
       SET elo_rating = GREATEST(100, elo_rating + $2),
           xp = xp + $3,
           level = 1 + ((xp + $3) / 200),
           last_seen_at = NOW()
       WHERE id = $1`,
      [params.userId, params.eloDelta, xpGain]
    );

    const winInc = params.won ? 1 : 0;
    const lossInc = !params.won && !params.draw ? 1 : 0;
    const drawInc = params.draw ? 1 : 0;

    await client.query(
      `UPDATE user_stats
       SET total_matches = total_matches + 1,
           wins = wins + $2,
           losses = losses + $3,
           draws = draws + $4,
           win_streak = CASE WHEN $2 = 1 THEN win_streak + 1 ELSE 0 END,
           best_win_streak = GREATEST(best_win_streak, CASE WHEN $2 = 1 THEN win_streak + 1 ELSE best_win_streak END),
           total_score = total_score + $5,
           fastest_win_sec = CASE
             WHEN $2 = 1 AND (fastest_win_sec IS NULL OR $6 < fastest_win_sec) THEN $6
             ELSE fastest_win_sec
           END,
           avg_accuracy = ROUND(((avg_accuracy * total_matches) + $7) / (total_matches + 1), 2),
           updated_at = NOW()
       WHERE user_id = $1`,
      [
        params.userId,
        winInc,
        lossInc,
        drawInc,
        params.score,
        params.durationSec,
        params.accuracy,
      ]
    );

    await client.query('COMMIT');
    return getUserStatsById(params.userId);
  } catch (err) {
    await client.query('ROLLBACK');
    throw err;
  } finally {
    client.release();
  }
}

export async function getFriendsForUser(userId: string) {
  const res = await pgPool.query(
    `SELECT f.id AS friendship_id, f.status, f.requester_id, f.addressee_id,
            u.id AS friend_id, u.username, u.display_name, u.elo_rating, u.level
     FROM friendships f
     JOIN users u ON u.id = CASE WHEN f.requester_id = $1 THEN f.addressee_id ELSE f.requester_id END
     WHERE (f.requester_id = $1 OR f.addressee_id = $1)
       AND f.status IN ('accepted', 'pending')
     ORDER BY f.updated_at DESC`,
    [userId]
  );
  return res.rows;
}

export async function createFriendRequest(requesterId: string, targetUsername: string) {
  const target = await findUserByUsername(targetUsername);
  if (!target) return { error: 'NOT_FOUND' as const };
  if (target.id === requesterId) return { error: 'SELF_REQUEST' as const };

  const existing = await pgPool.query(
    `SELECT id, status FROM friendships
     WHERE LEAST(requester_id, addressee_id) = LEAST($1::uuid, $2::uuid)
       AND GREATEST(requester_id, addressee_id) = GREATEST($1::uuid, $2::uuid)`,
    [requesterId, target.id]
  );
  if (existing.rows.length > 0) {
    return { error: 'ALREADY_EXISTS' as const, status: existing.rows[0].status };
  }

  const inserted = await pgPool.query(
    `INSERT INTO friendships (requester_id, addressee_id, status)
     VALUES ($1, $2, 'pending')
     RETURNING id, status`,
    [requesterId, target.id]
  );
  return { friendship: inserted.rows[0], target };
}

export async function acceptFriendRequest(friendshipId: string, userId: string) {
  const res = await pgPool.query(
    `UPDATE friendships
     SET status = 'accepted', updated_at = NOW()
     WHERE id = $1 AND addressee_id = $2 AND status = 'pending'
     RETURNING id, status`,
    [friendshipId, userId]
  );
  return res.rows[0] ?? null;
}

export async function removeFriendship(friendshipId: string, userId: string) {
  const res = await pgPool.query(
    `DELETE FROM friendships
     WHERE id = $1 AND (requester_id = $2 OR addressee_id = $2)
     RETURNING id`,
    [friendshipId, userId]
  );
  return (res.rowCount ?? 0) > 0;
}

export async function saveChatMessage(params: {
  channel: string;
  senderId: string;
  senderName: string;
  content: string;
}) {
  const res = await pgPool.query(
    `INSERT INTO chat_messages (channel, sender_id, sender_name, content)
     VALUES ($1, $2, $3, $4)
     RETURNING id, channel, sender_id, sender_name, content, created_at`,
    [params.channel, params.senderId, params.senderName, params.content]
  );
  return res.rows[0];
}

export async function getChatHistory(channel: string, limit = 50) {
  const res = await pgPool.query(
    `SELECT id, channel, sender_id, sender_name, content, created_at
     FROM chat_messages
     WHERE channel = $1
     ORDER BY created_at DESC
     LIMIT $2`,
    [channel, limit]
  );
  return res.rows.reverse();
}

export async function getTopLeaderboardFromPg(limit = 50) {
  const res = await pgPool.query(
    `SELECT u.id, u.username, u.display_name, u.elo_rating, u.level,
            s.wins, s.total_matches, s.total_score
     FROM users u
     JOIN user_stats s ON s.user_id = u.id
     ORDER BY u.elo_rating DESC
     LIMIT $1`,
    [limit]
  );
  return res.rows;
}
