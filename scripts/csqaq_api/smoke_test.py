import sys
sys.path.insert(0, "/my_project/python/csqaq_api")
sys.path.insert(0, "/my_project/python")
from kline_service import fetch_full_kline
mode = sys.argv[1] if len(sys.argv) > 1 else "one"
if mode == "one":
    d, m = fetch_full_kline(good_id=58, max_pages=1)
elif mode == "three":
    d, m = fetch_full_kline(good_id=58, max_pages=3)
else:
    d, m = fetch_full_kline(good_id=58, max_pages=30)
print("META", m)
print("N", len(d))
