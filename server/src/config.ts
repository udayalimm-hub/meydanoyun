import os from 'node:os';

export const config = {
  port: Number(process.env.PORT ?? 8080),
  host: process.env.HOST ?? '0.0.0.0',
  instanceId: process.env.INSTANCE_ID ?? os.hostname(),
  databaseUrl:
    process.env.DATABASE_URL ??
    'postgresql://meydan:meydan_secret@localhost:5432/meydanoyun',
  redisUrl: process.env.REDIS_URL ?? 'redis://localhost:6379',
  jwtSecret:
    process.env.JWT_SECRET ?? 'dev-change-this-in-production-meydanoyun-secret',
  corsOrigin: process.env.CORS_ORIGIN ?? '*',
  rateLimitMaxPerMinute: Number(process.env.RATE_LIMIT_MAX ?? 120),
};
