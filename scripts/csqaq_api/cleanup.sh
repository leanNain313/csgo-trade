#!/bin/bash
free -m | head -n 3
ps aux | grep '[c]hromium' | wc -l
ps aux | grep '[s]moke_test' | wc -l
ps aux | grep '[c]hromium' | awk '{print $2}' | xargs -r kill 2>/dev/null
ps aux | grep '[s]moke_test' | awk '{print $2}' | xargs -r kill 2>/dev/null
sleep 2
ps aux | grep '[c]hromium' | wc -l
free -m | head -n 2
echo CLEANED
