const fs = require('fs');
const path = require('path');
const http = require('http');
const { spawn, execSync } = require('child_process');
const { ROOT_DIR } = require('./utils');

const WEB_DIR = path.join(ROOT_DIR, 'web');
const TESTS_DIR = path.join(ROOT_DIR, 'tests');

function runNodeScript(scriptName, envOverrides = {}) {
  return new Promise((resolve, reject) => {
    const child = spawn(process.execPath, [path.join(__dirname, scriptName)], {
      cwd: TESTS_DIR,
      stdio: 'inherit',
      env: { ...process.env, ...envOverrides },
    });
    child.on('exit', (code) => {
      if (code === 0) resolve();
      else reject(new Error(`${scriptName} exited with code ${code}`));
    });
  });
}

async function isReachable(url) {
  try {
    const res = await fetch(url, { signal: AbortSignal.timeout(1500) });
    return res.status < 500;
  } catch {
    return false;
  }
}

function startStaticWebServer() {
  const distDir = path.join(WEB_DIR, 'dist');
  if (!fs.existsSync(distDir)) {
    console.log('[LocalRunner] Building web/ production bundle...');
    execSync('npm install && npm run build', { cwd: WEB_DIR, stdio: 'inherit' });
  }

  const mimeTypes = {
    '.html': 'text/html; charset=utf-8',
    '.js': 'application/javascript; charset=utf-8',
    '.css': 'text/css; charset=utf-8',
    '.svg': 'image/svg+xml',
    '.png': 'image/png',
    '.json': 'application/json',
  };

  const server = http.createServer((req, res) => {
    const reqPath = (req.url || '/').split('?')[0];
    let filePath = path.join(distDir, reqPath === '/' ? 'index.html' : reqPath);
    if (!fs.existsSync(filePath) || fs.statSync(filePath).isDirectory()) {
      filePath = path.join(distDir, 'index.html');
    }
    const ext = path.extname(filePath);
    res.writeHead(200, { 'Content-Type': mimeTypes[ext] || 'application/octet-stream' });
    fs.createReadStream(filePath).pipe(res);
  });

  return new Promise((resolve) => {
    server.listen(4173, '127.0.0.1', () => {
      console.log('[LocalRunner] Serving web/dist on http://127.0.0.1:4173');
      resolve(server);
    });
  });
}

function startLocalApiServer() {
  // Lightweight local PHP-compatible JSON responder if XAMPP/PHP is not running
  const server = http.createServer((req, res) => {
    res.writeHead(200, { 'Content-Type': 'application/json' });
    res.end(JSON.stringify({ success: false, message: 'Local QA test responder' }));
  });
  return new Promise((resolve) => {
    server.listen(8000, '127.0.0.1', () => {
      console.log('[LocalRunner] Local API test responder on http://127.0.0.1:8000');
      resolve(server);
    });
  });
}

async function main() {
  const webUrl = process.env.WEB_URL || 'http://127.0.0.1:4173';
  const apiUrl = process.env.API_URL || 'http://127.0.0.1:8000';

  let webServer = null;
  let apiServer = null;

  if (!(await isReachable(webUrl))) {
    webServer = await startStaticWebServer();
  }
  if (!(await isReachable(`${apiUrl}/get_awareness.php`))) {
    apiServer = await startLocalApiServer();
  }

  const env = { WEB_URL: webUrl, API_URL: apiUrl };
  let hadFailure = false;

  try {
    for (const script of [
      'run-selenium.js',
      'run-appium.js',
      'run-load.js',
      'run-security.js',
    ]) {
      try {
        await runNodeScript(script, env);
      } catch (err) {
        console.error(`[LocalRunner] ${script} failed:`, err.message);
        hadFailure = true;
      }
    }
    await runNodeScript('consolidate-report.js', env);
  } finally {
    if (webServer) webServer.close();
    if (apiServer) apiServer.close();
  }

  if (hadFailure) process.exit(1);
}

main().catch((err) => {
  console.error('[LocalRunner] Fatal:', err);
  process.exit(1);
});
