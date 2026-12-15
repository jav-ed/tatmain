"""Exercise termination with an isolated fake Gradle client. No build or shared lock."""
import fcntl
import json
import os
from pathlib import Path
import signal
import subprocess
import sys
import tempfile
import time
import unittest


class RunnerTest(unittest.TestCase):
    def test_termination_finishes_cleanup_while_locked(self):
        with tempfile.TemporaryDirectory() as work:
            root = Path(work)
            wrapper = root / "gradlew"
            wrapper.write_text("""#!/usr/bin/env python3
import fcntl, os, sys, time
from pathlib import Path
private = Path.cwd() / '.gradle/test-runner-home'
assert Path(os.environ['GRADLE_USER_HOME']) == private
if '--stop' in sys.argv:
    for path in (private / 'run.lock', Path('build.lock')):
        with path.open('a') as lock:
            try:
                fcntl.flock(lock, fcntl.LOCK_EX | fcntl.LOCK_NB)
            except BlockingIOError:
                continue
            raise AssertionError(f'Lock released before cleanup: {path}')
    Path('stopped').touch()
else:
    Path('child').write_text(str(os.getpid()))
    time.sleep(20)
""")
            wrapper.chmod(0o700)
            code = f"""import sys
sys.path.insert(0, {str(Path(__file__).resolve().parent)!r})
import run
run.ROOT = run.Path.cwd()
run.BUILD_LOCK = 'build.lock'
run.available_memory_mib = lambda: 8192
run.main()
"""
            with subprocess.Popen([sys.executable, "-c", code, "fast"], cwd=root,
                                  env=dict(os.environ, GRADLE_USER_HOME=work),
                                  stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True) as runner:
                deadline = time.monotonic() + 5
                while not (root / "child").exists() and runner.poll() is None and time.monotonic() < deadline:
                    time.sleep(0.02)
                runner.terminate()
                log, _ = runner.communicate(timeout=10)
                self.assertEqual(runner.returncode, 128 + signal.SIGTERM, log)
            self.assertTrue((root / "stopped").exists(), log)
            with self.assertRaises(ProcessLookupError):
                os.kill(int((root / "child").read_text()), 0)
            report, = (root / "Scratch/Test_Runs").glob("*.json")
            result = json.loads(report.read_text())
            self.assertEqual(result["outcome"], "INTERRUPTED")
            self.assertEqual(result["exit_code"], runner.returncode)
            with (root / "build.lock").open("a") as lock:
                fcntl.flock(lock, fcntl.LOCK_EX | fcntl.LOCK_NB)


if __name__ == "__main__":
    unittest.main()
