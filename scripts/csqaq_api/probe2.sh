#!/bin/bash
which curl || echo NOCURL
curl -sS -L --max-time 25 'https://csqaq.com/goods/58' -A 'Mozilla/5.0' -o /tmp/goods58.html
echo CURL_EXIT $?
ls -la /tmp/goods58.html || echo NOFILE
