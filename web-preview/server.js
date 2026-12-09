const http = require('http');
const fs = require('fs');
const path = require('path');
const https = require('https');
const os = require('os');

const PORT = process.env.PORT || 3000;
const PUBLIC_DIR = path.join(__dirname, 'public');

const MIME_TYPES = {
  '.html': 'text/html; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.js': 'application/javascript; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.svg': 'image/svg+xml',
  '.png': 'image/png'
};

function measureHttpsHeadMs(targetUrl, timeoutMs = 1800) {
  return new Promise((resolve) => {
    const start = process.hrtime.bigint();
    let settled = false;
    const done = (val) => {
      if (!settled) {
        settled = true;
        resolve(val);
      }
    };

    try {
      const req = https.request(
        targetUrl,
        { method: 'HEAD', timeout: timeoutMs },
        (res) => {
          res.resume();
          const elapsedMs = Number(process.hrtime.bigint() - start) / 1e6;
          done(Math.max(1, Math.round(elapsedMs)));
        }
      );
      req.on('error', () => done(null));
      req.on('timeout', () => {
        req.destroy();
        done(null);
      });
      req.end();
    } catch {
      done(null);
    }
  });
}

function getLocalIp() {
  const nets = os.networkInterfaces();
  for (const name of Object.keys(nets)) {
    for (const net of nets[name] || []) {
      if (net.family === 'IPv4' && !net.internal) {
        return { iface: name, ip: net.address };
      }
    }
  }
  return { iface: 'wlan0', ip: '192.168.1.24' };
}

const server = http.createServer(async (req, res) => {
  // Allow any preview host/origin
  res.setHeader('Access-Control-Allow-Origin', '*');
  res.setHeader('Access-Control-Allow-Methods', 'GET, POST, OPTIONS');
  res.setHeader('Access-Control-Allow-Headers', 'Content-Type');

  if (req.method === 'OPTIONS') {
    res.writeHead(204, {
      'Access-Control-Allow-Headers': 'Content-Type, Range, If-Range',
      'Access-Control-Expose-Headers': 'Content-Length, Content-Range, Accept-Ranges, Content-Disposition'
    });
    res.end();
    return;
  }

  const parsedUrl = new URL(req.url, `http://${req.headers.host || 'localhost'}`);
  const pathname = parsedUrl.pathname;

  // API: Client-side ultra-fast echo ping for browser RTT measurement
  if (pathname === '/api/ping') {
    const ghLatency = await measureHttpsHeadMs('https://api.github.com', 1500);
    const npmLatency = await measureHttpsHeadMs('https://registry.npmjs.org', 1500);
    const netInfo = getLocalIp();
    res.writeHead(200, {
      'Content-Type': 'application/json; charset=utf-8',
      'Cache-Control': 'no-store'
    });
    res.end(
      JSON.stringify({
        ok: true,
        serverTimestamp: Date.now(),
        upstreamEdges: {
          githubEdgeMs: ghLatency,
          npmEdgeMs: npmLatency
        },
        deviceInfo: netInfo
      })
    );
    return;
  }

  // API: Speedtest & Multi-Range Turbo Download payload generator (supports RFC 7233 Range)
  if (pathname === '/api/speedtest/down' || pathname === '/api/turbo-sample.bin') {
    const requestedMb = Math.min(16, Math.max(1, Number(parsedUrl.searchParams.get('mb') || 8)));
    const fullSize = requestedMb * 1024 * 1024;
    const rangeHeader = req.headers['range'];

    let startByte = 0;
    let endByte = fullSize - 1;
    let statusCode = 200;

    if (rangeHeader && /^bytes=\d+-\d*$/i.test(rangeHeader.trim())) {
      const parts = rangeHeader.replace(/bytes=/i, '').split('-');
      startByte = Math.min(fullSize - 1, Math.max(0, parseInt(parts[0], 10) || 0));
      endByte = parts[1] ? Math.min(fullSize - 1, parseInt(parts[1], 10)) : fullSize - 1;
      if (endByte < startByte) endByte = startByte;
      statusCode = 206;
    }

    const totalBytes = endByte - startByte + 1;
    const chunk = Buffer.alloc(64 * 1024, 0x61);
    const headers = {
      'Content-Type': 'application/octet-stream',
      'Content-Length': totalBytes,
      'Accept-Ranges': 'bytes',
      'Content-Disposition': 'attachment; filename="Tweaker_Test_Archive_8MB.bin"',
      'Cache-Control': 'no-store',
      'Access-Control-Expose-Headers': 'Content-Length, Content-Range, Accept-Ranges, Content-Disposition'
    };
    if (statusCode === 206) {
      headers['Content-Range'] = `bytes ${startByte}-${endByte}/${fullSize}`;
    }

    res.writeHead(statusCode, headers);
    let sent = 0;
    function writeNext() {
      let ok = true;
      while (sent < totalBytes && ok) {
        const remaining = totalBytes - sent;
        const slice = remaining >= chunk.length ? chunk : chunk.subarray(0, remaining);
        sent += slice.length;
        if (sent >= totalBytes) {
          res.end(slice);
        } else {
          ok = res.write(slice);
        }
      }
      if (sent < totalBytes) {
        res.once('drain', writeNext);
      }
    }
    writeNext();
    return;
  }

  // API: Speedtest Upload sink
  if (pathname === '/api/speedtest/up' && req.method === 'POST') {
    let bytesReceived = 0;
    const startNs = process.hrtime.bigint();
    req.on('data', (chunk) => {
      bytesReceived += chunk.length;
    });
    req.on('end', () => {
      const elapsedSec = Math.max(0.02, Number(process.hrtime.bigint() - startNs) / 1e9);
      const mbps = (bytesReceived * 8) / (elapsedSec * 1e6);
      res.writeHead(200, {
        'Content-Type': 'application/json; charset=utf-8',
        'Cache-Control': 'no-store'
      });
      res.end(JSON.stringify({ ok: true, bytesReceived, mbps: Number(mbps.toFixed(2)) }));
    });
    return;
  }

  // API: Source tree summary of Android project
  if (pathname === '/api/android-files') {
    res.writeHead(200, { 'Content-Type': 'application/json; charset=utf-8' });
    res.end(
      JSON.stringify({
        packageName: 'id.tweaker.netbooster',
        minSdk: 24,
        targetSdk: 37,
        architecture: 'Kotlin 2.4 + Jetpack Compose + Local Split-Route VpnService + Foreground Keep-Alive',
        modules: [
          'MainActivity.kt',
          'service/TweakerDnsVpnService.kt',
          'service/PingStabilizerService.kt',
          'engine/NetworkAnalyzerEngine.kt',
          'viewmodel/TweakerViewModel.kt',
          'ui/TweakerAppScreen.kt'
        ]
      })
    );
    return;
  }

  // Static files
  let safePath = pathname === '/' ? '/index.html' : pathname;
  safePath = path.normalize(safePath).replace(/^(\.\.[/\\])+/, '');
  const filePath = path.join(PUBLIC_DIR, safePath);

  if (!filePath.startsWith(PUBLIC_DIR)) {
    res.writeHead(403);
    res.end('Forbidden');
    return;
  }

  fs.readFile(filePath, (err, content) => {
    if (err) {
      fs.readFile(path.join(PUBLIC_DIR, 'index.html'), (err2, fallback) => {
        if (err2) {
          res.writeHead(404);
          res.end('Not Found');
          return;
        }
        res.writeHead(200, { 'Content-Type': 'text/html; charset=utf-8' });
        res.end(fallback);
      });
      return;
    }
    const ext = path.extname(filePath).toLowerCase();
    res.writeHead(200, { 'Content-Type': MIME_TYPES[ext] || 'application/octet-stream' });
    res.end(content);
  });
});

server.listen(PORT, '0.0.0.0', () => {
  console.log(`Tweaker NetBooster Interactive Android Preview listening on http://0.0.0.0:${PORT}`);
});
