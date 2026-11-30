#!/usr/bin/env python3
"""Read-only checks + synthetic localhost API writes for new Week 8 features.

Requires the Java API and Docker PostgreSQL running locally. Does not print credentials.
No claims are made about a passing run until a real run produces a pass log.
"""
import argparse
import datetime as dt
import json
import secrets
import sys
from urllib.parse import quote
from urllib.request import Request, urlopen
from urllib.error import HTTPError


def request(base, method, path, payload=None, token=None):
    data = json.dumps(payload).encode() if payload is not None else None
    headers = {'Accept': 'application/json'}
    if data is not None:
        headers['Content-Type'] = 'application/json'
    if token:
        headers['Authorization'] = 'Bearer ' + token
    req = Request(base + path, data=data, headers=headers, method=method)
    try:
        with urlopen(req, timeout=20) as response:
            body = response.read().decode('utf8')
            return response.status, json.loads(body) if body else None
    except HTTPError as err:
        body = err.read().decode('utf8')
        try:
            parsed = json.loads(body)
        except ValueError:
            parsed = None
        return err.code, parsed


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--base-url', default='http://localhost:8080')
    args = parser.parse_args()
    base = args.base_url.rstrip('/')
    if not (base.startswith('http://localhost:') or base.startswith('http://127.0.0.1:')):
        parser.error('Safety requirement: URL must be localhost')
    suffix = secrets.token_hex(6)
    password = 'LocalWeek8-' + secrets.token_urlsafe(15) + '!'
    checks = []

    def check(label, method, path, payload, token, status):
        actual, body = request(base, method, path, payload, token)
        outcome = 'PASS' if actual == status else 'FAIL'
        checks.append(outcome)
        print(f'{outcome} {label}: expected={status}, actual={actual}')
        if actual != status:
            raise AssertionError(f'{label} failed: {body.get("message") if isinstance(body,dict) else "unexpected HTTP"}')
        return body

    def register(role):
        data = {'email': f'week8_{role.lower()}_{secrets.token_hex(3)}_{suffix}@example.invalid',
                'password': password, 'phone': '5550001111', 'role': role}
        return check('register-'+role, 'POST', '/api/v1/auth/register', data, None, 201)['accessToken']

    try:
        owner, first, second = register('BARBER'), register('CUSTOMER'), register('CUSTOMER')
        shop = check('create-shop', 'POST', '/api/v1/shops',
                     {'name': 'Week8 Kufi ' + suffix, 'city': 'Istanbul', 'district': 'Gungoren',
                      'address': 'Local synthetic data', 'openingTime': '09:00', 'closingTime': '18:00'},owner,201)
        shop_id = shop['shopId']
        service = check('create-service','POST',f'/api/v1/shops/{shop_id}/services',
                        {'name':'Haircut','durationMinutes':45,'price':250},owner,201)
        sid = service['serviceId']
        found = check('search-name','GET',f'/api/v1/shops?name={quote(suffix)}',None,None,200)
        if not any(s['shopId'] == shop_id for s in found):
            raise AssertionError('Search result omitted newly created shop')
        found = check('search-name-and-district','GET',
                      f'/api/v1/shops?name={quote(suffix)}&district=GUNGOREN',None,None,200)
        if not any(s['shopId'] == shop_id for s in found):
            raise AssertionError('Combined search omitted shop')
        staff = check('list-default-staff','GET',f'/api/v1/shops/{shop_id}/staff',None,None,200)
        default_staff_id=next(s['staffId'] for s in staff if s['defaultStaff'])
        other = check('add-staff','POST',f'/api/v1/shops/{shop_id}/staff',{'name':'Ayse'},owner,201)
        second_staff_id=other['staffId']
        day=(dt.datetime.now()+dt.timedelta(days=8)).date()
        start=dt.datetime.combine(day,dt.time(14,0)).isoformat(timespec='seconds')
        new_start=dt.datetime.combine(day,dt.time(15,0)).isoformat(timespec='seconds')
        slots_path = f'/api/v1/shops/{shop_id}/slots?serviceId={sid}&staffId={default_staff_id}&date={day}'
        slots = check('available-slots','GET',slots_path,None,None,200)
        if not any(dt.datetime.fromisoformat(s['startTime']) == dt.datetime.fromisoformat(start) for s in slots):
            raise AssertionError('14:00 should be available before booking')
        payload = {'shopId':shop_id, 'serviceId':sid, 'staffId':default_staff_id, 'startTime':start}
        first_booking=check('book-default-staff','POST','/api/v1/appointments',payload,first,201)
        check('reject-same-staff-overlap','POST','/api/v1/appointments',payload,second,409)
        other_payload = dict(payload, staffId=second_staff_id)
        check('allow-independent-staff','POST','/api/v1/appointments',other_payload,second,201)
        after = check('hide-booked-slot','GET',slots_path,None,None,200)
        if any(dt.datetime.fromisoformat(s['startTime']) == dt.datetime.fromisoformat(start) for s in after):
            raise AssertionError('Booked time unexpectedly available')
        ident=first_booking['appointmentId']
        check('deny-other-customer-reschedule','PATCH',f'/api/v1/appointments/{ident}/reschedule',
              {'startTime':new_start},second,403)
        check('reschedule-owner','PATCH',f'/api/v1/appointments/{ident}/reschedule',
              {'startTime':new_start},first,200)
        check('forbid-future-review','POST',f'/api/v1/appointments/{ident}/review',
              {'stars':5,'comment':'Not visited yet'},first,409)
        check('cancel-rescheduled','PATCH',f'/api/v1/appointments/{ident}/cancel',None,first,200)
        check('list-reviews','GET',f'/api/v1/shops/{shop_id}/reviews',None,None,200)
        check('reject-unknown-staff','POST','/api/v1/appointments',dict(payload,staffId=999999999),first,404)
    except Exception as exc:
        print('Failure:',str(exc)[:220],file=sys.stderr)
        print('SUMMARY:',checks.count('PASS'),'PASS,',checks.count('FAIL'),'FAIL')
        return 1
    print(f'SUMMARY: {len(checks)} PASS, 0 FAIL (local API; test account data added)')
    return 0

if __name__=='__main__':
    sys.exit(main())
