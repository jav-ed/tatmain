#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.12"
# ///
"""Read Cloudflare analytics with the explicitly injected account/token; never run inference or change billing."""
import argparse
from datetime import datetime, timezone
import json
import math
import os
import re
from urllib.error import HTTPError
from urllib.request import Request, HTTPRedirectHandler, build_opener


class NoRedirect(HTTPRedirectHandler):
    def redirect_request(self, *_):
        raise ValueError('Refusing a redirect of the authenticated Cloudflare analytics request')


def query(document, variables=None):
    account, token = os.environ.get('CLOUDFLARE_ACCOUNT_ID', ''), os.environ.get('CLOUDFLARE_AI_TOKEN', '')
    if not re.fullmatch('[a-f0-9]{32}', account) or not token:
        raise ValueError('Use the explicit Cloudflare AI Fnox config to inject account ID and token')
    request = Request('https://api.cloudflare.com/client/v4/graphql',
                      data=json.dumps({'query':document, 'variables':variables or {}}).encode(),
                      headers={'Authorization':'Bearer ' + token, 'Content-Type':'application/json'}, method='POST')
    try:
        with build_opener(NoRedirect()).open(request, timeout=30) as response:
            raw = response.read(2 * 1024 * 1024 + 1)
    except HTTPError as error:
        raise ValueError(f'Cloudflare analytics returned HTTP {error.code}; no inference was made') from None
    if len(raw) > 2 * 1024 * 1024:
        raise ValueError('Cloudflare analytics response exceeds the 2 MiB bound')
    result = json.loads(raw)
    # GraphQL errors are nullable; null means no errors, not zero account usage.
    errors = result.get('errors')
    if errors is not None:
        if not isinstance(errors, list): raise ValueError('Malformed GraphQL error collection')
        if errors: raise ValueError('Cloudflare analytics refused the query: ' + '; '.join(row['message'] for row in errors))
    if not isinstance(result.get('data'), dict):
        raise ValueError('Cloudflare analytics supplied no data object; usage is unknown')
    return result['data']


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--inspect-type', help='inspect the live provider schema without querying inference data')
    parser.add_argument('--field-prefix', help='limit schema output to fields with this prefix')
    parser.add_argument('--whisper-seconds', type=float, help='estimate Turbo neurons for this many audio seconds; never run inference')
    args = parser.parse_args()
    if args.inspect_type:
        if not re.fullmatch('[A-Za-z_][A-Za-z_0-9]{0,150}', args.inspect_type):
            raise ValueError('Schema type must be a plain GraphQL identifier')
        type_query = 'name kind ofType { name kind ofType { name kind ofType { name kind } } }'
        data = query('query($name:String!) { __type(name:$name) { name fields { name args { name type { '+type_query+' } } type { '+type_query+' } } inputFields { name type { '+type_query+' } } } }', {'name':args.inspect_type})
        if data['__type'] is None: raise ValueError('Cloudflare exposes no schema type named ' + args.inspect_type)
        def name(value):
            return value['name'] if value['name'] else name(value['ofType'])
        result = {'type':args.inspect_type, 'fields':[]}
        for rows in (data['__type']['fields'], data['__type']['inputFields']):
            if rows is None: continue
            for row in rows:
                if args.field_prefix and not row['name'].startswith(args.field_prefix): continue
                item = {'field':row['name'], 'type':name(row['type'])}
                if row.get('args'): item['arguments'] = {arg['name']:name(arg['type']) for arg in row['args']}
                result['fields'].append(item)
        print(json.dumps(result, indent=2)); return
    now = datetime.now(timezone.utc)
    start = now.replace(hour=0,minute=0,second=0,microsecond=0)
    data = query('query($account:string!,$start:Time!,$end:Time!) { viewer { accounts(filter:{accountTag:$account}) { aiInferenceAdaptiveGroups(limit:1,filter:{datetime_geq:$start,datetime_lt:$end}) { count sum { totalNeurons totalAudioSeconds } } } } }',
                 {'account':os.environ['CLOUDFLARE_ACCOUNT_ID'], 'start':start.isoformat(), 'end':now.isoformat()})
    accounts = data['viewer']['accounts']
    if not isinstance(accounts, list) or len(accounts) != 1:
        raise ValueError('Analytics did not return exactly the selected account; usage is unknown')
    rows = accounts[0]['aiInferenceAdaptiveGroups']
    if not isinstance(rows, list) or len(rows) > 1:
        raise ValueError('Analytics supplied an invalid daily aggregate; usage is unknown')
    report = {'checked_utc':now.isoformat(), 'window_start_utc':start.isoformat(),
              'daily_free_neurons':10000, 'aggregate_rows':len(rows), 'inference_requests':0,
              'limitation':'Analytics can lag; this is not the billing balance or a guarantee of free execution.'}
    if not rows:
        report.update(reported_neurons=None, estimated_free_neurons_remaining=None,
                      state='No inference rows reported in this UTC day; exact usage is unavailable, not asserted as zero.')
    else:
        neurons = rows[0]['sum']['totalNeurons']
        if type(neurons) not in (int,float) or not math.isfinite(neurons) or neurons < 0:
            raise ValueError('Analytics supplied no valid neuron total; usage is unknown')
        report.update(reported_neurons=neurons, estimated_free_neurons_remaining=max(0,10000-neurons),
                      reported_requests=rows[0]['count'], reported_audio_seconds=rows[0]['sum']['totalAudioSeconds'])
    if args.whisper_seconds is not None:
        if not math.isfinite(args.whisper_seconds) or not 0 < args.whisper_seconds <= 4500:
            raise ValueError('Whisper estimate needs a positive duration of at most 4500 seconds')
        report.update(planned_whisper_seconds=args.whisper_seconds,
                      planned_whisper_neurons=args.whisper_seconds/60*46.63,
                      neuron_rate_verified='2026-10-29: 46.63 neurons per Turbo audio minute')
    print(json.dumps(report, indent=2))


if __name__ == '__main__':
    try: main()
    except (ValueError, OSError) as error:
        raise SystemExit(str(error))
