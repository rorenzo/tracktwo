#!/usr/bin/env python3
# TrackTwo - Copyright (C) 2026 rorenzo. Free software under the GNU GPL v3 or later: see LICENSE.txt.
"""VER-019: real settings/catalog/playback/media-session smoke on a local Android emulator.

Credentials are read locally and sent through stdin to a private, immediately consumed device file.
Never print credentials, library titles, authenticated URLs or server payloads.
"""
import argparse
import datetime
import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
import urllib.parse

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('--serial', default='emulator-5556')
parser.add_argument('--base-url', required=True)
parser.add_argument('--credentials', type=Path, required=True)
parser.add_argument('--report-dir', type=Path, default=Path('dist/streaming-20261213/emulatore/streaming'))
args = parser.parse_args()
url = urllib.parse.urlsplit(args.base_url)
if url.scheme != 'https' or url.username or url.password or url.query or url.fragment:
    parser.error('Serve un URL HTTPS senza credenziali, query o frammenti.')
lines = [line.strip() for line in args.credentials.read_text().splitlines() if line.strip()]
if len(lines) != 2:
    parser.error('Il file deve contenere utente e password su due righe non vuote.')
root = args.report_dir
root.mkdir(parents=True, exist_ok=True)
# adb of the SDK named by ANDROID_SDK_ROOT or ANDROID_HOME, otherwise the one on the PATH
_sdk = os.environ.get('ANDROID_SDK_ROOT') or os.environ.get('ANDROID_HOME')
adb = [str(Path(_sdk) / 'platform-tools' / 'adb') if _sdk else (shutil.which('adb') or 'adb'), '-s', args.serial]

def call(*arguments, data=None, timeout=90):
    return subprocess.run(adb + list(arguments), input=data, stdout=subprocess.PIPE,
                          stderr=subprocess.STDOUT, timeout=timeout)

apk = Path('app/build/outputs/apk/dev/debug/TrackTwo-1.0.0-dev-debug.apk')
test = Path('app/build/outputs/apk/androidTest/dev/debug/TrackTwo-1.0.0-dev-debug-androidTest.apk')
report = {'date_utc': datetime.datetime.now(datetime.timezone.utc).isoformat(),
          'serial': args.serial, 'apk_sha256': hashlib.sha256(apk.read_bytes()).hexdigest()}
try:
    for artifact in [apk, test]:
        if call('install', '-r', str(artifact)).returncode:
            raise RuntimeError('Installazione APK non riuscita.')
    call('shell', 'wm', 'size', '720x1280')
    call('shell', 'wm', 'density', '320')
    call('shell', 'settings', 'put', 'system', 'font_scale', '1.0')
    call('shell', 'logcat', '-c')
    payload = json.dumps({'server': args.base_url, 'username': lines[0], 'password': lines[1]}).encode()
    command = "run-as com.smallsnap.tracktwo.dev sh -c 'cat > files/streaming-smoke.json'"
    if call('shell', '-T', command, data=payload).returncode:
        raise RuntimeError('Trasferimento privato del dato di prova non riuscito.')
    result = call('shell', 'am', 'instrument', '-w', '-e', 'mode', 'streaming',
                  'com.smallsnap.tracktwo.dev.test/com.poupa.vinylmusicplayer.LayoutSmokeInstrumentation', timeout=900)
    log = result.stdout.decode(errors='replace')
    # The runner emits only static step names; redact defensively before writing a local report.
    for secret in lines:
        log = log.replace(secret, '[redacted]')
    (root / 'instrumentation.txt').write_text(log)
    report['passed'] = 'INSTRUMENTATION_RESULT: result=PASS' in log
    print(log)
    for name in ['library-artists', 'library-artist-albums', 'library-album-tracks', 'library-search']:
        image = call('exec-out', 'run-as', 'com.smallsnap.tracktwo.dev', 'cat', 'files/layout-smoke/' + name + '.png').stdout
        if image.startswith(b'\x89PNG'):
            (root / (name + '.png')).write_bytes(image)
    crash = call('logcat', '-d', '-b', 'crash').stdout.decode(errors='replace')
    for secret in lines:
        crash = crash.replace(secret, '[redacted]')
    (root / 'crash-log.txt').write_text(crash)
    report['crash_log_empty'] = not crash.strip()
except (OSError, RuntimeError, subprocess.TimeoutExpired) as error:
    report['passed'] = False
    report['error'] = type(error).__name__
    print('Prova non completata: ' + type(error).__name__)
finally:
    call('shell', 'run-as', 'com.smallsnap.tracktwo.dev', 'rm', '-f', 'files/streaming-smoke.json')
    (root / 'rapporto-streaming.json').write_text(json.dumps(report, indent=2) + '\n')
raise SystemExit(0 if report.get('passed') else 1)
