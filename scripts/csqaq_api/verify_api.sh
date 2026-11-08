#!/bin/bash
echo '=== delta 1day ==='
curl -s --max-time 120 'http://127.0.0.1:8091/api/csqaq/kline/delta?goodId=58&periods=1day' | python3 -c "import json,sys; d=json.load(sys.stdin); print('code',d['code'],'msg',str(d['message'])[:100]); pts=(d.get('data') or {}).get('points') or []; print('n',len(pts),'meta',(d.get('data') or {}).get('meta'))"
echo '=== full single page 1hour ==='
curl -s --max-time 120 'http://127.0.0.1:8091/api/csqaq/kline?goodId=58&periods=1hour&full=false' | python3 -c "import json,sys; d=json.load(sys.stdin); print('code',d['code'],'msg',str(d['message'])[:100]); pts=(d.get('data') or {}).get('points') or []; print('n',len(pts),'first',str(pts[0])[:120] if pts else None)"
