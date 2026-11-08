/**
 * 一键启动：静态页面 + 内置 CORS 代理（/proxy）
 * 用法：node dev-server.js
 * 打开 http://localhost:3080/http-tester.html ，第三方接口会自动走同源代理，无浏览器跨域问题。
 */
const http = require('http');
const fs = require('fs');
const path = require('path');
const { setCors, handleProxyRequest } = require('./lib/cors-proxy-core');

const PORT = Number(process.env.PORT) || 3080;
const ROOT = __dirname;

const MIME = {
  '.html': 'text/html; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.js': 'text/javascript; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.png': 'image/png',
  '.jpg': 'image/jpeg',
  '.svg': 'image/svg+xml',
  '.ico': 'image/x-icon',
};

function serveStatic(req, res) {
  if (req.method !== 'GET' && req.method !== 'HEAD') {
    res.writeHead(405);
    res.end('Method Not Allowed');
    return;
  }

  let urlPath = decodeURIComponent((req.url || '/').split('?')[0]);
  if (urlPath === '/') urlPath = '/index.html';

  const filePath = path.normalize(path.join(ROOT, urlPath));
  if (!filePath.startsWith(ROOT)) {
    res.writeHead(403);
    res.end('Forbidden');
    return;
  }

  fs.stat(filePath, function (err, stat) {
    if (err || !stat.isFile()) {
      res.writeHead(404, { 'Content-Type': 'text/plain; charset=utf-8' });
      res.end('Not Found');
      return;
    }
    const ext = path.extname(filePath).toLowerCase();
    res.writeHead(200, { 'Content-Type': MIME[ext] || 'application/octet-stream' });
    if (req.method === 'HEAD') {
      res.end();
      return;
    }
    fs.createReadStream(filePath).pipe(res);
  });
}

const server = http.createServer(async function (req, res) {
  const handled = await handleProxyRequest(req, res);
  if (handled) return;
  serveStatic(req, res);
});

server.on('error', function (err) {
  if (err.code === 'EADDRINUSE') {
    console.error('端口 ' + PORT + ' 已被占用。请关闭占用进程或设置环境变量 PORT=其他端口');
  } else {
    console.error(err);
  }
  process.exit(1);
});

server.listen(PORT, function () {
  console.log('');
  console.log('  API 测试页（含跨域代理）已启动');
  console.log('  首页:      http://localhost:' + PORT + '/');
  console.log('  HTTP 测试: http://localhost:' + PORT + '/http-tester.html');
  console.log('  代理接口:  POST http://localhost:' + PORT + '/proxy');
  console.log('');
});
