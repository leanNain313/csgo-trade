#!/bin/bash
python3 - <<'PYEOF'
import re
src = open('/tmp/umi.js', encoding='utf-8', errors='replace').read()
i = src.find('rizat')
print('AUTH_CTX:')
print(src[max(0,i-2500):i+800])
print()
print('=== sub/kline callers ===')
for m in re.finditer(r'sub/kline', src):
    s = m.start()
    print(src[max(0,s-1500):s+300])
    print('-----')
    break
PYEOF
