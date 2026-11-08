#!/bin/bash
cd /tmp
curl -sS --max-time 60 'https://csqaq.com/umi.cacaf30cad5c3dbb8412.1790413591071.js' -A 'Mozilla/5.0' -o /tmp/umi.js
echo CURL_EXIT $?
ls -la /tmp/umi.js
grep -o -E '.{0,60}chartAll.{0,60}' /tmp/umi.js | head -n 10
echo '===AUTH==='
grep -o -E '.{0,60}authorization.{0,60}' /tmp/umi.js | head -n 20
