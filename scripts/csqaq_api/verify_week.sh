#!/bin/bash
curl -s --max-time 150 'http://127.0.0.1:8091/api/csqaq/kline?goodId=58&periods=1week&full=false' -o /tmp/week.json
python3 - <<'PYEOF'
import json
d = json.load(open('/tmp/week.json', encoding='utf-8'))
print('code', d['code'], 'msg', str(d['message'])[:120])
pts = (d.get('data') or {}).get('points') or []
print('n', len(pts))
if pts:
    print('first', str(pts[0])[:160])
    print('last', str(pts[-1])[:160])
PYEOF
