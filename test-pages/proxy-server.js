/**
 * 仅 CORS 代理（可选）。推荐直接用 node dev-server.js（页面+代理一体）。
 */
const http = require('http');
const { handleProxyRequest } = require('./lib/cors-proxy-core');

const PORT = Number(process.env.PROXY_PORT) || 8765;

const server = http.createServer(async function (req, res) {
  const handled = await handleProxyRequest(req, res);
  if (!handled) {
    res.writeHead(404, { 'Content-Type': 'text/plain; charset=utf-8' });
    res.end('Use POST /proxy with JSON: { method, url, headers?, body? }');
  }
});

server.on('error', function (err) {
  if (err.code === 'EADDRINUSE') {
    console.error('端口 ' + PORT + ' 已被占用（可能已有 proxy 在运行）。可直接使用，或结束占用进程后再启动。');
  } else {
    console.error(err);
  }
  process.exit(1);
});

server.listen(PORT, function () {
  console.log('CORS proxy: http://localhost:' + PORT + '/proxy');
});
