import type { IncomingMessage } from 'node:http';
import crypto from 'node:crypto';
import { WebSocketServer, WebSocket } from 'ws';
import { verifyJwt, type JwtPayload } from '../auth/jwt.js';
import { saveChatMessage } from '../db/postgres.js';
import {
  markUserOffline,
  markUserOnline,
  publishRealtimeEvent,
  redis,
  redisSub,
} from '../redis/redisClient.js';

interface ClientSession {
  ws: WebSocket;
  user: JwtPayload;
  channels: Set<string>;
  roomId: string | null;
}

const clients = new Set<ClientSession>();
const BUS_CHANNEL = 'meydan:realtime:bus';

interface BusEnvelope {
  type: 'chat:message' | 'room:event' | 'match:matched';
  channel?: string;
  roomId?: string;
  targetUserIds?: string[];
  payload: unknown;
}

export async function setupWebSocketGateway(server: import('node:http').Server) {
  const wss = new WebSocketServer({ server, path: '/ws' });

  await redisSub.subscribe(BUS_CHANNEL);
  redisSub.on('message', (channel, rawMessage) => {
    if (channel !== BUS_CHANNEL) return;
    try {
      const envelope = JSON.parse(rawMessage) as BusEnvelope;
      for (const client of clients) {
        if (client.ws.readyState !== WebSocket.OPEN) continue;

        if (envelope.type === 'chat:message' && envelope.channel) {
          if (client.channels.has(envelope.channel)) {
            client.ws.send(JSON.stringify({ type: 'chat:message', data: envelope.payload }));
          }
        } else if (envelope.type === 'room:event' && envelope.roomId) {
          if (client.roomId === envelope.roomId) {
            client.ws.send(JSON.stringify({ type: 'room:event', data: envelope.payload }));
          }
        } else if (envelope.type === 'match:matched' && envelope.targetUserIds) {
          if (envelope.targetUserIds.includes(client.user.sub)) {
            client.ws.send(JSON.stringify({ type: 'match:matched', data: envelope.payload }));
          }
        }
      }
    } catch {
      // Ignore malformed bus event
    }
  });

  wss.on('connection', async (ws: WebSocket, req: IncomingMessage) => {
    const url = new URL(req.url ?? '/ws', 'http://localhost');
    const token = url.searchParams.get('token') ?? '';
    const user = verifyJwt(token);

    if (!user) {
      ws.close(4001, 'Yetkisiz bağlantı');
      return;
    }

    const session: ClientSession = {
      ws,
      user,
      channels: new Set(['global']),
      roomId: null,
    };
    clients.add(session);
    await markUserOnline(user.sub, user.username);

    ws.send(
      JSON.stringify({
        type: 'session:ready',
        data: { userId: user.sub, username: user.username, displayName: user.displayName },
      })
    );

    ws.on('message', async (raw) => {
      try {
        const msg = JSON.parse(raw.toString()) as {
          type: string;
          channel?: string;
          content?: string;
          gameType?: string;
          roomId?: string;
          move?: unknown;
        };

        if (msg.type === 'ping') {
          await markUserOnline(user.sub, user.username);
          ws.send(JSON.stringify({ type: 'pong', ts: Date.now() }));
          return;
        }

        if (msg.type === 'chat:subscribe' && msg.channel) {
          session.channels.add(msg.channel);
          return;
        }

        if (msg.type === 'chat:send' && msg.content) {
          const clean = msg.content.trim().slice(0, 500);
          if (!clean) return;
          const channel = msg.channel ?? 'global';
          const saved = await saveChatMessage({
            channel,
            senderId: user.sub,
            senderName: user.displayName,
            content: clean,
          });
          await publishRealtimeEvent(BUS_CHANNEL, {
            type: 'chat:message',
            channel,
            payload: saved,
          } satisfies BusEnvelope);
          return;
        }

        if (msg.type === 'queue:join') {
          const gameType = msg.gameType ?? 'kelime_duellosu';
          const queueKey = `matchmaking:queue:${gameType}`;
          const opponentRaw = await redis.lpop(queueKey);

          if (opponentRaw) {
            const opponent = JSON.parse(opponentRaw) as {
              userId: string;
              username: string;
              displayName: string;
            };
            if (opponent.userId !== user.sub) {
              const roomId = crypto.randomUUID();
              await publishRealtimeEvent(BUS_CHANNEL, {
                type: 'match:matched',
                targetUserIds: [user.sub, opponent.userId],
                payload: {
                  roomId,
                  gameType,
                  players: [
                    { userId: opponent.userId, displayName: opponent.displayName },
                    { userId: user.sub, displayName: user.displayName },
                  ],
                },
              } satisfies BusEnvelope);
              return;
            }
          }

          await redis.rpush(
            queueKey,
            JSON.stringify({
              userId: user.sub,
              username: user.username,
              displayName: user.displayName,
            })
          );
          ws.send(JSON.stringify({ type: 'queue:waiting', data: { gameType } }));
          return;
        }

        if (msg.type === 'room:join' && msg.roomId) {
          session.roomId = msg.roomId;
          await publishRealtimeEvent(BUS_CHANNEL, {
            type: 'room:event',
            roomId: msg.roomId,
            payload: { event: 'player_joined', userId: user.sub, displayName: user.displayName },
          } satisfies BusEnvelope);
          return;
        }

        if (msg.type === 'room:move' && msg.roomId) {
          await publishRealtimeEvent(BUS_CHANNEL, {
            type: 'room:event',
            roomId: msg.roomId,
            payload: {
              event: 'move',
              userId: user.sub,
              displayName: user.displayName,
              move: msg.move,
            },
          } satisfies BusEnvelope);
        }
      } catch {
        ws.send(JSON.stringify({ type: 'error', message: 'Geçersiz mesaj formatı' }));
      }
    });

    ws.on('close', async () => {
      clients.delete(session);
      await markUserOffline(user.sub);
    });
  });

  return wss;
}
