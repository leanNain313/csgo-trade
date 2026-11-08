#!/bin/bash
grep -o -i -E '.{0,80}authorization.{0,80}' /tmp/umi.js | head -n 30
echo '===INTERCEPTOR==='
grep -o -E '.{0,80}interceptors.{0,120}' /tmp/umi.js | head -n 10
echo '===CHARTALL-CTX==='
python3 - <<'PYEOF'
import re
src = open('/tmp/umi.js', encoding='utf-8', errors='replace').read()
i = src.find('/proxies/api/v1/info/simple/chartAll')
print(src[max(0,i-3000):i+500])
PYEOF
