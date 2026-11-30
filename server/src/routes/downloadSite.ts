import fs from 'node:fs';
import path from 'node:path';
import type { FastifyInstance, FastifyReply, FastifyRequest } from 'fastify';

const PUBLIC_HTML_PATH = path.resolve(process.cwd(), 'public', 'index.html');
const SERVER_APK_PATH = path.resolve(process.cwd(), 'downloads', 'meydanoyun-latest.apk');
const WORKSPACE_APK_PATH = path.resolve(process.cwd(), '..', 'apk', 'MeydanOyun.apk');

function resolveApkPath(): string | null {
  if (fs.existsSync(SERVER_APK_PATH)) return SERVER_APK_PATH;
  if (fs.existsSync(WORKSPACE_APK_PATH)) return WORKSPACE_APK_PATH;
  return null;
}

const FALLBACK_HTML = `<!DOCTYPE html>
<html lang="tr">
<head><meta charset="UTF-8"><title>MeydanOyun İndir</title></head>
<body style="font-family:sans-serif;background:#090d16;color:#f9fafb;padding:32px;">
  <h1>MeydanOyun Android İndirme Merkezi</h1>
  <p>APK dosyasını indirmek için <code>/downloads/meydanoyun-latest.apk</code> bağlantısını kullanın.</p>
</body>
</html>`;

export async function registerDownloadRoutes(app: FastifyInstance) {
  const serveLandingPage = async (_request: FastifyRequest, reply: FastifyReply) => {
    const html = fs.existsSync(PUBLIC_HTML_PATH)
      ? fs.readFileSync(PUBLIC_HTML_PATH, 'utf8')
      : FALLBACK_HTML;
    return reply.type('text/html; charset=utf-8').send(html);
  };

  app.get('/', serveLandingPage);
  app.get('/indir', serveLandingPage);
  app.get('/download', serveLandingPage);

  app.get('/api/v1/release', async () => {
    const apkPath = resolveApkPath();
    const exists = apkPath !== null;
    const sizeBytes = apkPath ? fs.statSync(apkPath).size : 0;
    return {
      appName: 'MeydanOyun',
      packageId: 'com.aistudio.meydanoyun.trkmz',
      versionName: '1.0',
      versionCode: 1,
      minSdk: 24,
      apkAvailable: exists,
      sizeMb: exists ? Number((sizeBytes / (1024 * 1024)).toFixed(2)) : 0,
      downloadUrl: '/downloads/meydanoyun-latest.apk',
    };
  });

  app.get('/downloads/meydanoyun-latest.apk', async (_request: FastifyRequest, reply: FastifyReply) => {
    const apkPath = resolveApkPath();
    if (!apkPath) {
      return reply.code(404).send({
        error: 'APK dosyası henüz sunucuya yüklenmedi.',
        hint: 'Android APK dosyasını server/downloads/meydanoyun-latest.apk yoluna yerleştirin veya AI Studio Ayarlar menüsünden APK oluşturun.',
      });
    }
    const stream = fs.createReadStream(apkPath);
    return reply
      .header('Content-Type', 'application/vnd.android.package-archive')
      .header('Content-Disposition', 'attachment; filename="meydanoyun-latest.apk"')
      .send(stream);
  });
}
