#!/usr/bin/env python3
# TrackTwo - Copyright (C) 2026 rorenzo. Free software under the GNU GPL v3 or later: see LICENSE.txt.
"""VER-019: install APKs and run actual Android layouts; captures remain local in dist/."""
import subprocess,time,json,hashlib,datetime,argparse,os,shutil
from pathlib import Path
# adb of the SDK named by ANDROID_SDK_ROOT or ANDROID_HOME, otherwise the one on the PATH
_sdk=os.environ.get('ANDROID_SDK_ROOT') or os.environ.get('ANDROID_HOME')
adb=str(Path(_sdk)/'platform-tools'/'adb') if _sdk else (shutil.which('adb') or 'adb')
parser=argparse.ArgumentParser(description=__doc__);parser.add_argument('--serial');parser.add_argument('--report-dir',type=Path,default=Path('dist/streaming-20261213/emulatore'));args=parser.parse_args()
root=args.report_dir;root.mkdir(parents=True,exist_ok=True)
def call(serial,*args,timeout=45):return subprocess.run([adb,'-s',serial,*args],stdout=subprocess.PIPE,stderr=subprocess.STDOUT,timeout=timeout)
serial=None
for _ in range(240):
    devices=subprocess.check_output([adb,'devices'],text=True)
    for candidate in ([args.serial] if args.serial else ['emulator-5554','emulator-5556']):
        if candidate+'\tdevice' in devices:
            try:r=call(candidate,'shell','getprop','sys.boot_completed',timeout=15)
            except subprocess.TimeoutExpired:continue
            if r.stdout.strip()==b'1':serial=candidate;break
    if serial:break
    time.sleep(2)
if not serial:raise SystemExit('No emulator completed boot')
(root/'serial.txt').write_text(serial+'\n');print('Emulator ready:',serial,flush=True)
apk=Path('app/build/outputs/apk/dev/debug/TrackTwo-1.0.0-dev-debug.apk');test=Path('app/build/outputs/apk/androidTest/dev/debug/TrackTwo-1.0.0-dev-debug-androidTest.apk')
for artifact in [apk,test]:
    r=call(serial,'install','-r',str(artifact),timeout=90);print(r.stdout.decode(),flush=True)
    if r.returncode:raise SystemExit('APK install failed')
for key in ['window_animation_scale','transition_animation_scale','animator_duration_scale']:call(serial,'shell','settings','put','global',key,'0')
call(serial,'shell','input','keyevent','82')
configs=[('portrait',720,1280,320,'1.0'),('large-font',720,1280,320,'1.5'),('landscape',1280,720,320,'1.3')]
report={'date_utc':datetime.datetime.now(datetime.timezone.utc).isoformat(),'serial':serial,'apk_sha256':hashlib.sha256(apk.read_bytes()).hexdigest(),'android':call(serial,'shell','getprop','ro.build.version.release').stdout.decode().strip(),'api':call(serial,'shell','getprop','ro.build.version.sdk').stdout.decode().strip(),'checks':[]}
for name,w,h,density,font in configs:
    dest=root/name;dest.mkdir(exist_ok=True)
    call(serial,'shell','wm','size',f'{w}x{h}');call(serial,'shell','wm','density',str(density));call(serial,'shell','settings','put','system','font_scale',font);time.sleep(3)
    call(serial,'shell','logcat','-c')
    r=call(serial,'shell','am','instrument','-w','com.smallsnap.tracktwo.dev.test/com.poupa.vinylmusicplayer.LayoutSmokeInstrumentation',timeout=600)
    log=r.stdout.decode(errors='replace');(dest/'instrumentation.txt').write_text(log);print(name+': '+log,flush=True)
    for image in ['about-top','about-support','about-bottom','streaming-settings-top','streaming-settings-bottom']:
        data=call(serial,'exec-out','run-as','com.smallsnap.tracktwo.dev','cat','files/layout-smoke/'+image+'.png').stdout
        if data.startswith(b'\x89PNG'): (dest/(image+'.png')).write_bytes(data)
    logs=call(serial,'logcat','-d','-b','crash').stdout.decode(errors='replace');(dest/'crash-log.txt').write_text(logs)
    report['checks'].append({'configuration':name,'width':w,'height':h,'density':density,'font_scale':font,'passed':'INSTRUMENTATION_RESULT: result=PASS' in log,'crash_log_empty':not logs.strip()})
    (root/'rapporto-layout.json').write_text(json.dumps(report,indent=2)+'\n')
print('Layout report:',root/'rapporto-layout.json',flush=True)
