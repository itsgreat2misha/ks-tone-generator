# SPDX-License-Identifier: Apache-2.0
"""Compile and run the RunPadding/RunDrain Java self-check.

The padding decision and the drain watermarks live in pure-Java
classes with no Android dependencies, so this test compiles them
with the harness in tools/RunPaddingCheck.java and runs it on the
host JVM. Skipped when no JDK is available.
"""
import os
import shutil
import subprocess
import tempfile
import unittest
from pathlib import Path

TOOLS = Path(__file__).resolve().parent
ROOT = TOOLS.parent


def _java_tool(name):
    java_home = os.environ.get('JAVA_HOME')
    if java_home:
        candidate = Path(java_home) / 'bin' / name
        if candidate.exists():
            return str(candidate)
    return shutil.which(name)


class RunPaddingTests(unittest.TestCase):
    def test_padding_and_drain_watermarks(self):
        javac = _java_tool('javac')
        java = _java_tool('java')
        if not javac or not java:
            self.skipTest('no JDK available')
        with tempfile.TemporaryDirectory() as temp:
            out = Path(temp) / 'classes'
            out.mkdir()
            sources = [
                str(ROOT / 'src/tonegenerator/RunPadding.java'),
                str(ROOT / 'src/tonegenerator/RunDrain.java'),
                str(TOOLS / 'RunPaddingCheck.java'),
            ]
            subprocess.run([javac, '-d', str(out), *sources], check=True)
            result = subprocess.run(
                [java, '-cp', str(out), 'tonegenerator.RunPaddingCheck'],
                capture_output=True, text=True)
            self.assertEqual(result.returncode, 0,
                             result.stdout + result.stderr)
            self.assertIn('RunPaddingCheck OK', result.stdout)


if __name__ == '__main__':
    unittest.main()
