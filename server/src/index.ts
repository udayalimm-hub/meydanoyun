import Fastify from 'fastify';
import cors from '@fastify/cors';
import { config } from './config.js';
import { pgPool } from './db/postgres.js';
import { redis, redisSub } from './redis/redisClient.js';
import { registerApiRoutes } from './routes/api.js';
import { registerDownloadRoutes } from './routes/downloadSite.js';
import { setupWebSocketGateway } from './ws/gateway.js';

async function main() {
  const app = Fastify({ logger: true });

  await app.register(cors, {
    origin: config.corsOrigin === '*' ? true : config.corsOrigin,
  });

  await registerDownloadRoutes(app);
  await registerApiRoutes(app);
  await setupWebSocketGateway(app.server);

  await app.listen({ port: config.port, host: config.host });
  app.log.info(
    `MeydanOyun sunucusu (${config.instanceId}) ${config.host}:${config.port} üzerinde aktif`
  );

  const shutdown = async () => {
    app.log.info('Sunucu güvenli şekilde kapatılıyor...');
    await app.close();
    await pgPool.end();
    redis.disconnect();
    redisSub.disconnect();
    process.exit(0);
  };

  process.on('SIGTERM', shutdown);
  process.on('SIGINT', shutdown);
}

main().catch((err) => {
  console.error('Sunucu başlatma hatası:', err);
  process.exit(1);
});
