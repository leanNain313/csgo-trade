#!/bin/bash
python3 - <<'PYEOF'
import re
src = open('/tmp/umi.js', encoding='utf-8', errors='replace').read()
print('--- hour/week keys ---')
for pat in ['1hour', '4hour', '1week', '1day', '1month', '15min', '30min', '1min']:
    print(pat, src.count(pat))
print('--- UI labels ---')
for m in re.finditer(r'[0-9][^"]{0,6}(小时|分钟|周线|日线|月线|分时)', src):
    print(m.group(0))
    break
idx = 0
for m in re.finditer(r'小时', src):
    if idx < 10:
        print(repr(src[max(0,m.start()-80):m.start()+40]))
        idx += 1
PYEOF
