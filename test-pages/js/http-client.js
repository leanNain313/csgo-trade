function createHeaderRow(key, value) {
  const row = document.createElement('div');
  row.className = 'header-row';
  row.innerHTML = `
    <input type="text" class="header-key" placeholder="Header 名称，如 X-Api-Key" value="${escapeAttr(key || '')}">
    <input type="text" class="header-value" placeholder="Header 值" value="${escapeAttr(value || '')}">
    <button type="button" class="btn btn-danger btn-sm" onclick="removeHeaderRow(this)">删除</button>
  `;
  return row;
}

function escapeAttr(str) {
  return String(str)
    .replace(/&/g, '&amp;')
    .replace(/"/g, '&quot;')
    .replace(/</g, '&lt;');
}

function addHeaderRow(key, value) {
  document.getElementById('header-list').appendChild(createHeaderRow(key, value));
}

function removeHeaderRow(btn) {
  const list = document.getElementById('header-list');
  if (list.children.length <= 1) {
    btn.closest('.header-row').querySelector('.header-key').value = '';
    btn.closest('.header-row').querySelector('.header-value').value = '';
    return;
  }
  btn.closest('.header-row').remove();
}

function collectHeaders() {
  const headers = {};
  document.querySelectorAll('#header-list .header-row').forEach(function (row) {
    const key = row.querySelector('.header-key').value.trim();
    const value = row.querySelector('.header-value').value.trim();
    if (key) {
      headers[key] = value;
    }
  });
  return headers;
}

function formatJson(data) {
  if (data === null || data === undefined) {
    return '(空响应体)';
  }
  if (typeof data === 'string') {
    try {
      return JSON.stringify(JSON.parse(data), null, 2);
    } catch (e) {
      return data;
    }
  }
  return JSON.stringify(data, null, 2);
}

function parseBodyData(data) {
  if (data === null || data === undefined) return null;
  if (typeof data === 'object') return data;
  if (typeof data === 'string') {
    try {
      return JSON.parse(data);
    } catch (e) {
      return { _raw: data };
    }
  }
  return { _raw: String(data) };
}

var GATEWAY_FAIL_REASONS = {
  FAIL_API_KEY: 'API Key 缺失或无效 — 请检查请求头 X-Api-Key 是否正确',
  FAIL_API_KEY_NOT_ALLOWED: 'API Key 不在该路由的允许列表中',
  FAIL_IP_BLACKLIST: '客户端 IP 命中黑名单，请求被网关拒绝',
  FAIL_IP_WHITELIST: '客户端 IP 不在白名单中，请求被网关拒绝',
  FAIL_APP_NOT_FOUND: '应用 ID 不存在 — 请检查请求头 X-App-Id',
  FAIL_SIGN: '请求签名校验失败 — 请检查 X-Sign、X-Timestamp、X-Nonce 等加密头',
  FAIL_DECRYPT: '请求体解密失败 — 请检查加密配置与密文格式',
  RATE_LIMITED: '触发限流规则，请求在网关层被拒绝（未转发到上游）',
};

function isGatewayUrl(url) {
  try {
    var u = new URL(url);
    return u.port === '9000' || u.hostname.indexOf('gateway') >= 0;
  } catch (e) {
    return url.indexOf(':9000') >= 0;
  }
}

function isAdminUrl(url) {
  try {
    var u = new URL(url);
    return u.port === '8888' || u.port === '8080';
  } catch (e) {
    return url.indexOf(':8888') >= 0 || url.indexOf(':8080') >= 0;
  }
}

var DEV_SERVER_ORIGIN = 'http://localhost:3080';

function isFilePageOrigin() {
  return window.location.protocol === 'file:';
}

function isHttpPageOrigin() {
  return window.location.protocol === 'http:' || window.location.protocol === 'https:';
}

function getProxyBase() {
  var el = document.getElementById('proxy-base');
  if (el && el.value.trim()) {
    return el.value.trim().replace(/\/$/, '');
  }
  if (isHttpPageOrigin()) {
    return window.location.origin;
  }
  return DEV_SERVER_ORIGIN;
}

function shouldUseCorsProxy(targetUrl) {
  var el = document.getElementById('use-cors-proxy');
  if (el && el.type === 'checkbox' && !el.checked) return false;
  if (!targetUrl) return true;
  return !isLocalTarget(targetUrl);
}

function isLocalTarget(urlStr) {
  try {
    var u = new URL(urlStr);
    if (u.hostname === 'localhost' || u.hostname === '127.0.0.1') return true;
    if (!isFilePageOrigin() && u.origin === window.location.origin) return true;
  } catch (e) {
    return false;
  }
  return false;
}

function getEffectiveRequestConfig(config) {
  var base = config._originalRequest || config;
  return {
    method: base.method,
    url: base.url,
    headers: base.headers,
  };
}

function applyCorsProxy(config) {
  if (!config.url || !shouldUseCorsProxy(config.url) || isLocalTarget(config.url)) {
    return config;
  }
  return {
    method: 'POST',
    url: getProxyBase() + '/proxy',
    headers: { 'Content-Type': 'application/json' },
    data: {
      method: (config.method || 'GET').toUpperCase(),
      url: config.url,
      headers: config.headers || {},
      body: config.data !== undefined && config.data !== null ? config.data : null,
    },
    validateStatus: config.validateStatus,
    _originalRequest: config,
  };
}

function updateCorsNotice() {
  var notice = document.getElementById('cors-notice');
  if (!notice) return;
  if (isFilePageOrigin()) {
    notice.style.display = 'block';
    notice.innerHTML = '当前是双击打开的 HTML（file://），浏览器无法直连第三方接口。请在本目录执行 <code>npm start</code> 或 <code>node dev-server.js</code>，再打开 <a href="' + DEV_SERVER_ORIGIN + '/http-tester.html">' + DEV_SERVER_ORIGIN + '/http-tester.html</a>。';
    return;
  }
  notice.style.display = 'none';
}

function extractFailReason(body, status) {
  var parsed = parseBodyData(body);
  if (!parsed) return null;

  var msg = parsed.message || parsed.msg || parsed.error || '';
  if (typeof msg === 'string') {
    for (var code in GATEWAY_FAIL_REASONS) {
      if (msg.indexOf(code) >= 0) return { code: code, text: GATEWAY_FAIL_REASONS[code] };
    }
    if (status === 429 && (msg.indexOf('Too Many') >= 0 || msg.indexOf('限流') >= 0)) {
      return { code: 'RATE_LIMITED', text: GATEWAY_FAIL_REASONS.RATE_LIMITED };
    }
    if (msg) return { code: 'MSG', text: msg };
  }

  if (parsed.code === 401) return { code: '401', text: parsed.message || '未授权' };
  if (parsed.code === 403) return { code: '403', text: parsed.message || '无访问权限' };
  if (parsed.code === 429) return { code: 'RATE_LIMITED', text: GATEWAY_FAIL_REASONS.RATE_LIMITED };
  return null;
}

function headersToLines(headers) {
  if (!headers) return [];
  var lines = [];
  Object.keys(headers).forEach(function (k) {
    lines.push(k + ': ' + headers[k]);
  });
  return lines;
}

function getHeader(headers, name) {
  if (!headers) return '';
  var lower = name.toLowerCase();
  for (var k in headers) {
    if (k.toLowerCase() === lower) return headers[k];
  }
  return '';
}

function analyzeResponse(reqConfig, resp, err, elapsed) {
  var effective = getEffectiveRequestConfig(reqConfig);
  var url = effective.url || '';
  var method = (effective.method || 'GET').toUpperCase();
  var viaGateway = isGatewayUrl(url);
  var viaAdmin = isAdminUrl(url);

  if (err && !resp) {
    var netMsg = err.message || '未知网络错误';
    var hint = '';
    if (netMsg.indexOf('Network Error') >= 0) {
      hint = '可能原因：未通过 dev-server 打开页面、代理未启动或目标不可达。请在 test-pages 目录执行 npm start，用 http://localhost:3080 打开本页；第三方 URL 会自动走 /proxy 转发';
    } else if (netMsg.indexOf('timeout') >= 0) {
      hint = '可能原因：请求超时，服务响应过慢或上游不可达';
    }
    return {
      level: 'fail',
      title: viaGateway ? '转发失败 — 无法连接网关' : '请求失败 — 网络异常',
      summary: netMsg,
      details: [
        ['请求地址', url],
        ['请求方法', method],
        ['耗时', elapsed + ' ms'],
        ['失败原因', netMsg],
        ['排查建议', hint || '请确认服务已启动且地址正确'],
      ],
      status: '-',
      traceId: '',
      headers: [],
      body: netMsg + (err.response ? '\n\n' + formatJson(err.response.data) : ''),
    };
  }

  var status = resp.status;
  var headers = resp.headers || {};
  var body = resp.data;
  var parsed = parseBodyData(body);
  var traceId = getHeader(headers, 'x-trace-id');
  var remaining = getHeader(headers, 'x-ratelimit-remaining');
  var reason = extractFailReason(body, status);
  var details = [
    ['请求地址', url],
    ['请求方法', method],
    ['HTTP 状态码', status],
    ['耗时', elapsed + ' ms'],
  ];
  if (traceId) details.push(['TraceId', traceId]);
  if (remaining !== '') details.push(['限流剩余配额', remaining]);

  var level, title, summary;

  if (status >= 200 && status < 300) {
    if (viaGateway) {
      var upstreamHint = '';
      if (parsed && parsed.data && parsed.data.message === 'Mock upstream response') {
        upstreamHint = '上游 Mock 服务已正常响应';
      } else if (parsed && parsed.code === 200) {
        upstreamHint = '上游服务已正常响应并返回业务数据';
      } else {
        upstreamHint = '网关鉴权/限流通过，已成功转发至上游并收到响应';
      }
      level = 'success';
      title = '转发成功';
      summary = upstreamHint;
      details.push(['转发结果', '网关 → 上游：成功']);
      details.push(['说明', summary]);
    } else if (viaAdmin && parsed && typeof parsed.code === 'number' && parsed.code !== 200) {
      level = 'fail';
      title = '请求失败';
      summary = parsed.message || '业务返回码 ' + parsed.code;
      details.push(['业务码', parsed.code]);
      details.push(['失败原因', summary]);
    } else if (parsed && parsed.code === 200) {
      level = 'success';
      title = '请求成功';
      summary = parsed.message || '接口调用成功';
      details.push(['业务码', parsed.code]);
      details.push(['说明', summary]);
    } else {
      level = 'success';
      title = viaAdmin ? '请求成功' : '请求成功';
      summary = 'HTTP ' + status + '，服务器已正常响应';
      details.push(['说明', summary]);
    }
  } else if (status === 429) {
    level = 'warn';
    title = viaGateway ? '转发失败 — 触发限流' : '请求被拒绝 — 限流';
    summary = reason ? reason.text : '请求频率超过限流阈值 (429 Too Many Requests)';
    details.push(['转发结果', viaGateway ? '网关层拒绝，未转发到上游' : '被限流']);
    details.push(['失败原因', summary]);
    details.push(['排查建议', '降低请求频率，或在管理台调整该路由的 QPS 限流配置']);
  } else if (status === 401 || status === 403) {
    level = 'fail';
    title = viaGateway ? '转发失败 — 鉴权未通过' : (status === 401 ? '请求失败 — 未登录' : '请求失败 — 无权限');
    summary = reason ? reason.text : (parsed && parsed.message) || ('HTTP ' + status);
    details.push(['转发结果', viaGateway ? '网关层拒绝，未转发到上游' : '鉴权/权限校验失败']);
    details.push(['失败原因', summary]);
    if (viaGateway) {
      details.push(['排查建议', '检查 X-Api-Key、Authorization (JWT) 等鉴权请求头是否正确']);
    } else {
      details.push(['排查建议', '请先登录获取 Token，或在请求头添加 Authorization: Bearer <token>']);
    }
  } else if (status === 404) {
    level = 'fail';
    title = viaGateway ? '转发失败 — 路由未匹配' : '请求失败 — 接口不存在';
    summary = viaGateway
      ? '网关未找到匹配的路由规则，请求未转发'
      : ((parsed && parsed.message) || 'HTTP 404 Not Found');
    details.push(['转发结果', viaGateway ? '未匹配路由，未转发' : '接口不存在']);
    details.push(['失败原因', summary]);
    details.push(['排查建议', viaGateway
      ? '在管理台创建对应路径的路由并发布配置 (POST /api/routes/publish)'
      : '请检查请求 URL 是否正确']);
  } else if (status === 502 || status === 503 || status === 504) {
    level = 'fail';
    title = '转发失败 — 上游服务异常';
    summary = (parsed && parsed.message) || ('HTTP ' + status + '，上游服务不可达或超时');
    details.push(['转发结果', '网关已匹配路由，但转发至上游失败']);
    details.push(['失败原因', summary]);
    details.push(['排查建议', '检查路由配置中的 upstreamUri 是否正确，确认 gateway-admin / Mock 服务已启动']);
  } else {
    level = 'fail';
    title = viaGateway ? '转发失败' : '请求失败';
    summary = reason ? reason.text : ((parsed && parsed.message) || ('HTTP ' + status));
    details.push(['失败原因', summary]);
    if (viaGateway) details.push(['转发结果', status >= 400 ? '网关或上游返回错误' : '未知']);
  }

  return {
    level: level,
    title: title,
    summary: summary,
    details: details,
    status: status,
    traceId: traceId,
    headers: headersToLines(headers),
    body: formatJson(body),
  };
}

function formatDetailsText(details) {
  return details.map(function (row) {
    return row[0] + '：' + row[1];
  }).join('\n');
}

function setResponseMeta(status, elapsed, err, level) {
  const statusEl = document.getElementById('resp-status');
  const timeEl = document.getElementById('resp-time');
  if (err && status === '-') {
    statusEl.textContent = '请求失败';
    statusEl.className = 'status-err';
    timeEl.textContent = elapsed + ' ms';
    return;
  }
  if (typeof status === 'string' && isNaN(Number(status))) {
    statusEl.textContent = status;
    statusEl.className = level === 'success' ? 'status-ok' : (level === 'warn' ? 'status-warn' : 'status-err');
    timeEl.textContent = elapsed + ' ms';
    return;
  }
  statusEl.textContent = status;
  statusEl.className = status >= 200 && status < 300 ? 'status-ok' : (status === 429 ? 'status-warn' : 'status-err');
  timeEl.textContent = elapsed + ' ms';
}

function showDetailedResult(result) {
  var bannerEl = document.getElementById('resp-result');
  if (bannerEl) {
    bannerEl.style.display = 'block';
    bannerEl.className = 'result-banner result-' + (result.level === 'success' ? 'success' : (result.level === 'warn' ? 'warn' : 'fail'));
    bannerEl.innerHTML = '<strong>' + result.title + '</strong><br>' + result.summary;
  }

  var summaryEl = document.getElementById('resp-summary');
  if (summaryEl) {
    summaryEl.style.display = 'block';
    summaryEl.textContent = formatDetailsText(result.details);
  }

  var traceEl = document.getElementById('resp-trace');
  if (traceEl) {
    traceEl.textContent = result.traceId || '-';
  }

  var hdrEl = document.getElementById('resp-headers');
  if (hdrEl) {
    hdrEl.textContent = result.headers.length ? result.headers.join('\n') : '-';
  }

  document.getElementById('response-body').textContent = result.body;
}

function showResponse(body, responseHeaders) {
  document.getElementById('response-body').textContent = body;
  const hdrEl = document.getElementById('resp-headers');
  if (hdrEl) {
    hdrEl.textContent = responseHeaders || '-';
  }
}

function clearResultDisplay() {
  var bannerEl = document.getElementById('resp-result');
  if (bannerEl) {
    bannerEl.style.display = 'none';
    bannerEl.textContent = '';
  }
  var summaryEl = document.getElementById('resp-summary');
  if (summaryEl) {
    summaryEl.style.display = 'none';
    summaryEl.textContent = '';
  }
}

function describeStatusLine(status, body) {
  var reason = extractFailReason(body, status);
  if (reason) return 'status=' + status + ' ' + reason.text;
  if (status === 429) return 'status=429 触发限流，未转发';
  if (status >= 200 && status < 300) return 'status=' + status + ' 转发成功';
  var parsed = parseBodyData(body);
  var msg = (parsed && parsed.message) ? (' — ' + parsed.message) : '';
  return 'status=' + status + msg;
}

async function sendRequest(options) {
  const method = document.getElementById('method').value;
  const url = document.getElementById('url').value.trim();
  const bodyText = document.getElementById('body').value.trim();
  const btn = document.getElementById('send-btn');

  if (!url) {
    alert('请填写请求地址');
    return;
  }

  const headers = collectHeaders();
  const config = {
    method: method,
    url: url,
    headers: headers,
    validateStatus: function () { return true; },
  };

  if (method !== 'GET' && method !== 'DELETE' && bodyText) {
    config.data = bodyText;
    if (!headers['Content-Type'] && !headers['content-type']) {
      config.headers['Content-Type'] = 'application/json';
    }
  }

  btn.disabled = true;
  btn.textContent = '发送中...';
  clearResultDisplay();
  showResponse('请求发送中...', '-');
  setResponseMeta('-', 0, false);

  const start = Date.now();
  const axiosConfig = applyCorsProxy(config);
  try {
    const resp = await axios(axiosConfig);
    const elapsed = Date.now() - start;
    const result = analyzeResponse(axiosConfig, resp, null, elapsed);
    setResponseMeta(result.status, elapsed, false, result.level);
    showDetailedResult(result);

    if (options && options.onSuccess) {
      options.onSuccess(resp, result);
    }
    return result;
  } catch (err) {
    const elapsed = Date.now() - start;
    const result = analyzeResponse(axiosConfig, err.response, err, elapsed);
    setResponseMeta('-', elapsed, true, result.level);
    showDetailedResult(result);
    return result;
  } finally {
    btn.disabled = false;
    btn.textContent = '发送请求';
  }
}

function initTester(defaults) {
  defaults = defaults || {};
  if (defaults.url) {
    document.getElementById('url').value = defaults.url;
  }
  if (defaults.method) {
    document.getElementById('method').value = defaults.method;
  }
  if (defaults.body) {
    document.getElementById('body').value = defaults.body;
  }
  if (defaults.headers && defaults.headers.length) {
    const list = document.getElementById('header-list');
    list.innerHTML = '';
    defaults.headers.forEach(function (h) {
      addHeaderRow(h.key, h.value);
    });
  } else {
    addHeaderRow('', '');
  }

  var proxyBaseInput = document.getElementById('proxy-base');
  if (proxyBaseInput && isHttpPageOrigin()) {
    proxyBaseInput.value = window.location.origin;
  }
  updateCorsNotice();

  document.getElementById('send-btn').addEventListener('click', function () {
    sendRequest(defaults.requestOptions || {});
  });
}

function saveToken(token) {
  localStorage.setItem('gateway_admin_token', token);
}

function getToken() {
  return localStorage.getItem('gateway_admin_token') || '';
}

function applyAuthHeader() {
  const token = getToken();
  if (!token) return;
  let found = false;
  document.querySelectorAll('#header-list .header-row').forEach(function (row) {
    const key = row.querySelector('.header-key').value.trim();
    if (key.toLowerCase() === 'authorization') {
      row.querySelector('.header-value').value = 'Bearer ' + token;
      found = true;
    }
  });
  if (!found) {
    addHeaderRow('Authorization', 'Bearer ' + token);
  }
}

function buildAxiosConfig() {
  const method = document.getElementById('method').value;
  const url = document.getElementById('url').value.trim();
  const bodyText = document.getElementById('body').value.trim();
  const headers = collectHeaders();
  const config = {
    method: method,
    url: url,
    headers: headers,
    validateStatus: function () { return true; },
  };
  if (method !== 'GET' && method !== 'DELETE' && bodyText) {
    config.data = bodyText;
    if (!headers['Content-Type'] && !headers['content-type']) {
      config.headers['Content-Type'] = 'application/json';
    }
  }
  return applyCorsProxy(config);
}

var rateLimitTestController = null;

function stopRateLimitTest() {
  if (rateLimitTestController) {
    rateLimitTestController.stop = true;
  }
}

function runRateLimitTest(options) {
  options = options || {};
  const rps = Math.max(1, parseInt(options.rps, 10) || 10);
  const durationSec = Math.max(1, parseInt(options.durationSec, 10) || 5);
  const url = document.getElementById('url').value.trim();
  if (!url) {
    alert('请填写请求地址');
    return Promise.resolve(null);
  }

  const intervalMs = 1000 / rps;
  const endTime = Date.now() + durationSec * 1000;
  const controller = { stop: false, timers: [], pending: 0 };
  rateLimitTestController = controller;

  const stats = { sent: 0, ok: 0, limited: 0, error: 0, results: [] };
  const startTime = Date.now();
  let seq = 0;

  function fireRequest() {
    if (controller.stop) return;
    seq += 1;
    const id = seq;
    const config = buildAxiosConfig();
    const reqStart = Date.now();
    stats.sent += 1;
    controller.pending += 1;

    axios(config).then(function (resp) {
      const elapsed = Date.now() - reqStart;
      if (resp.status === 429) {
        stats.limited += 1;
      } else if (resp.status >= 200 && resp.status < 300) {
        stats.ok += 1;
      } else {
        stats.error += 1;
      }
      stats.results.push('#' + id + '  ' + describeStatusLine(resp.status, resp.data) + '  time=' + elapsed + 'ms');
    }).catch(function (e) {
      stats.error += 1;
      stats.results.push('#' + id + '  ERROR: ' + e.message);
    }).finally(function () {
      controller.pending -= 1;
      if (options.onProgress) {
        options.onProgress(stats, Date.now() - startTime);
      }
    });
  }

  return new Promise(function (resolve) {
    function scheduleNext() {
      if (controller.stop || Date.now() >= endTime) {
        const waitDone = setInterval(function () {
          if (controller.pending === 0 || controller.stop) {
            clearInterval(waitDone);
            controller.timers.forEach(clearTimeout);
            rateLimitTestController = null;
            resolve({
              stats: stats,
              elapsed: Date.now() - startTime,
              rps: rps,
              durationSec: durationSec,
            });
          }
        }, 100);
        return;
      }
      fireRequest();
      const timer = setTimeout(scheduleNext, intervalMs);
      controller.timers.push(timer);
    }
    scheduleNext();
  });
}
