#!/bin/bash
pkill -f 'uvicorn app:app' 2>/dev/null
sleep 1
cd /my_project/python/csqaq_api
nohup python3 -m uvicorn app:app --host 127.0.0.1 --port 8091 --workers 1 --app-dir /my_project/python/csqaq_api > /tmp/uvicorn.log 2>&1 &
echo started
sleep 6
curl -s --max-time 10 'http://127.0.0.1:8091/health'
echo
