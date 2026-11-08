#!/bin/bash
rm -f /tmp/periods.log
nohup timeout 400 python3 -u /my_project/python/csqaq_api/probe_periods.py 1hour 4hour 1day 1week > /tmp/periods.log 2>&1 &
echo launched
