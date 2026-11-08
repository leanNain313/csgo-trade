#!/bin/bash
curl -sL --max-time 25 'https://csqaq.com/goods/58' -A 'Mozilla/5.0' -o /tmp/goods58.html
echo HTML_BYTES $(wc -c < /tmp/goods58.html)
grep -o -E '.{0,40}chartAll.{0,80}' /tmp/goods58.html | head -20
echo '--- script srcs ---'
grep -o -E '<script[^>]+src="[^"]+"' /tmp/goods58.html | head -30
