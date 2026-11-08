const https = require('https');
const http = require('http');
const { URL } = require('url');

const MAX_BODY = 10 * 1024 * 1024;

function setCors(res) {
  res.setHeader('Access-Control-Allow-Origin', '*');
  res.setHeader('Access-Control-Allow-Methods', 'GET, POST, PUT, DELETE, PATCH, OPTIONS');
  res.setHeader('Access-Control-Allow-Headers', '*');
  res.setHeader('Access-Control-Max-Age', '86400');
}

function readBody(req) {
  return new Promise(function (resolve, reject) {
    const chunks = [];
    let size = 0;
    req.on('data', function (chunk) {
      size += chunk.length;
      if (size > MAX_BODY) {
        reject(new Error('Request body too large'));
        req.destroy();
        return;
      }
      chunks.push(chunk);
    });
    req.on('end', function () {
      resolve(Buffer.concat(chunks).toString('utf8'));
    });
    req.on('error', reject);
  });
}

function forward(targetMethod, targetUrl, headers, body, res) {
  let parsed;
  try {
    parsed = new URL(targetUrl);
  } catch (e) {
    setCors(res);
    res.writeHead(400, { 'Content-Type': 'application/json; charset=utf-8' });
    res.end(JSON.stringify({ error: 'Invalid target URL' }));
    return;
  }

  if (parsed.protocol !== 'http:' && parsed.protocol !== 'https:') {
    setCors(res);
    res.writeHead(400, { 'Content-Type': 'application/json; charset=utf-8' });
    res.end(JSON.stringify({ error: 'Only http/https targets are allowed' }));
    return;
  }

  const forwardHeaders = Object.assign({}, headers || {});
  const hopByHop = [
    'connection', 'keep-alive', 'proxy-authenticate', 'proxy-authorization',
    'te', 'trailers', 'transfer-encoding', 'upgrade', 'host', 'content-length',
  ];
  hopByHop.forEach(function (name) {
    Object.keys(forwardHeaders).forEach(function (key) {
      if (key.toLowerCase() === name) delete forwardHeaders[key];
    });
  });

  const lib = parsed.protocol === 'https:' ? https : http;
  const hasBody = body != null && body !== '' &&
    targetMethod !== 'GET' && targetMethod !== 'HEAD' && targetMethod !== 'DELETE';

  if (hasBody && !forwardHeaders['Content-Type'] && !forwardHeaders['content-type']) {
    forwardHeaders['Content-Type'] = 'application/json';
  }
  if (hasBody) {
    const payload = typeof body === 'string' ? body : JSON.stringify(body);
    forwardHeaders['Content-Length'] = Buffer.byteLength(payload, 'utf8');
  }

  const options = {
    hostname: parsed.hostname,
    port: parsed.port || (parsed.protocol === 'https:' ? 443 : 80),
    path: parsed.pathname + parsed.search,
    method: targetMethod,
    headers: forwardHeaders,
  };

  const proxyReq = lib.request(options, function (proxyRes) {
    setCors(res);
    const outHeaders = Object.assign({}, proxyRes.headers);
    delete outHeaders['access-control-allow-origin'];
    res.writeHead(proxyRes.statusCode || 502, outHeaders);
    proxyRes.pipe(res);
  });

  proxyReq.on('error', function (err) {
    setCors(res);
    res.writeHead(502, { 'Content-Type': 'application/json; charset=utf-8' });
    res.end(JSON.stringify({ error: err.message || 'Upstream request failed' }));
  });

  if (hasBody) {
    const payload = typeof body === 'string' ? body : JSON.stringify(body);
    proxyReq.write(payload);
  }
  proxyReq.end();
}

async function handleProxyRequest(req, res) {
  setCors(res);

  if (req.method === 'OPTIONS') {
    res.writeHead(204);
    res.end();
    return true;
  }

  if (req.method !== 'POST') {
    return false;
  }

  const pathOnly = (req.url || '').split('?')[0];
  if (pathOnly !== '/proxy') {
    return false;
  }

  try {
    const raw = await readBody(req);
    const payload = raw ? JSON.parse(raw) : {};
    const method = String(payload.method || 'GET').toUpperCase();
    const url = String(payload.url || '').trim();
    if (!url) {
      res.writeHead(400, { 'Content-Type': 'application/json; charset=utf-8' });
      res.end(JSON.stringify({ error: 'Missing url' }));
      return true;
    }
    forward(method, url, payload.headers, payload.body, res);
    return true;
  } catch (e) {
    setCors(res);
    res.writeHead(400, { 'Content-Type': 'application/json; charset=utf-8' });
    res.end(JSON.stringify({ error: e.message || 'Bad request' }));
    return true;
  }
}

module.exports = {
  setCors,
  handleProxyRequest,
};
