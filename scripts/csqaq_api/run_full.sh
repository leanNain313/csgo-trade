#!/bin/bash
rm -f /tmp/slidefull.log /tmp/kline_ckpt.json
KLINE_CKPT=/tmp/kline_ckpt.json nohup timeout 560 python3 -u /my_project/python/csqaq_api/smoke_test.py full > /tmp/slidefull.log 2>&1 &
echo launched
