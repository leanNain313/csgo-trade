#!/bin/bash
python3 - <<'PYEOF'
import re
src = open('/tmp/umi.js', encoding='utf-8', errors='replace').read()
for m in re.finditer(r'periods', src):
    s = m.start()
    seg = src[max(0,s-200):s+200]
    if ('1hour' in seg or '4hour' in seg or '1day' in seg or '1week' in seg
            or 'hour' in seg.lower() or 'week' in seg.lower() or 'month' in seg.lower()):
        print(seg)
        print('======')
PYEOF
