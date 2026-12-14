"""Install, open and inspect the standalone demo on a guarded Android device."""
import argparse
from pathlib import Path
import subprocess
import sys
import time

ROOT = Path(__file__).resolve().parents[4]
sys.path.insert(0,str(ROOT/'.agents/skills/app-skills/Code/Device'))
from adb_tools import ADB, adb, ensure_awake, pick_serial, verify_installed_apk

PACKAGE = "com.javedab.motionlab"
APK = ROOT/"Code/Development/Design/MotionLab/build/outputs/apk/debug/MotionLab-debug.apk"
CAPTURES = ROOT/"Scratch/Screenshots/MotionLab"


def foreground(serial):
    ensure_awake(serial)
    if PACKAGE not in adb(serial,"shell","dumpsys window | grep mCurrentFocus"):
        sys.exit("Motion Lab is not in front. Stopped before interacting with another app.")


def open_lab(serial, solo=None):
    ensure_awake(serial)
    args = ["--es","solo",solo] if solo else []
    print(adb(serial,"shell","am","start","-S","-W","-n",PACKAGE+"/.LabActivity",*args))
    time.sleep(2)
    foreground(serial)


def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--install",action="store_true")
    parser.add_argument("--open",action="store_true")
    parser.add_argument("--modern",action="store_true",help="Open the Compose state machine check")
    parser.add_argument("--capture")
    parser.add_argument("--tap",nargs=2,type=int)
    parser.add_argument("--drag",nargs=4,type=int)
    args=parser.parse_args()
    serial=pick_serial(None)
    if args.install:
        print(adb(serial,"install","--user","0","-r",str(APK)))
        print(verify_installed_apk(serial,APK,PACKAGE))
    if args.open or args.modern:
        open_lab(serial, "RiveModern" if args.modern else None)
    if args.tap or args.drag:
        foreground(serial)
        gesture=["tap",*args.tap] if args.tap else ["swipe",*args.drag,650]
        adb(serial,"shell","input",*map(str,gesture))
        time.sleep(.45)
    if args.capture:
        foreground(serial)
        CAPTURES.mkdir(parents=True,exist_ok=True)
        path=CAPTURES/(args.capture+".png")
        with path.open('wb') as out:
            subprocess.run([ADB,'-s',serial,'exec-out','screencap','-p'],stdout=out,check=True)
        print(path)


if __name__=="__main__":
    main()
