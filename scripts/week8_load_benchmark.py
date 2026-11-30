#!/usr/bin/env python3
"""Opt-in localhost p95 latency probe; does NOT seed the required 500/5000 dataset.

For NFR-01, first prepare *separate test data*: 500 shops and 5000 appointments
and document actual counts. Then run this probe against the real PostgreSQL API.
"""
import argparse
import concurrent.futures
import datetime as dt
import statistics
import sys
import time
from urllib.parse import urlencode
from urllib.request import urlopen
from urllib.error import HTTPError, URLError


def main():
    parser=argparse.ArgumentParser(description='Kufi API p95 benchmark (no data modification)')
    parser.add_argument('--base-url',default='http://localhost:8080')
    parser.add_argument('--shop-id',type=int,required=True)
    parser.add_argument('--service-id',type=int,required=True)
    parser.add_argument('--staff-id',type=int,required=True)
    parser.add_argument('--district',default='Gungoren')
    parser.add_argument('--requests',type=int,default=250)
    parser.add_argument('--workers',type=int,default=50)
    args=parser.parse_args()
    if not (args.base_url.startswith('http://localhost:') or args.base_url.startswith('http://127.0.0.1:')):
        parser.error('Localhost only')
    if args.requests<50 or not 1<=args.workers<=50:
        parser.error('Use >=50 requests and 1-50 workers')
    day=(dt.date.today()+dt.timedelta(days=7)).isoformat()
    paths=[
        '/api/v1/shops?'+urlencode({'district':args.district}),
        f'/api/v1/shops/{args.shop_id}/slots?'+urlencode({'serviceId':args.service_id,
            'staffId':args.staff_id,'date':day})
    ]
    def fetch(path):
        start=time.perf_counter()
        try:
            with urlopen(args.base_url.rstrip('/')+path, timeout=15) as response:
                response.read()
                return (response.status,(time.perf_counter()-start)*1000)
        except HTTPError as e:
            return (e.code,(time.perf_counter()-start)*1000)
        except (URLError,TimeoutError):
            return (0,(time.perf_counter()-start)*1000)
    failed=False
    for path in paths:
        with concurrent.futures.ThreadPoolExecutor(max_workers=args.workers) as executor:
            samples=list(executor.map(fetch,[path]*args.requests))
        successes=sorted(ms for status,ms in samples if status==200)
        statuses={code:sum(status==code for status,_ in samples) for code in sorted(set(code for code,_ in samples))}
        if len(successes)!=len(samples):failed=True
        if successes:
            p95=successes[max(0,int((len(successes)*0.95+0.999999))-1)]
            print(f'{path.split("?")[0]}: p95={p95:.1f} ms, median={statistics.median(successes):.1f} ms, '
                  f'n={len(successes)}, workers={args.workers}, statuses={statuses}')
            if p95>=500:failed=True
        else:print(f'NO SUCCESSFUL RESPONSES: statuses={statuses}')
    print('Dataset prerequisite NOT independently confirmed by this script.')
    print('Do not claim NFR-01 PASS without 500 salons, 5000 appointments, and 50-worker evidence.')
    return 1 if failed else 0

if __name__=='__main__':sys.exit(main())
