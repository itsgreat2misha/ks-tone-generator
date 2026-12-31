#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Run the tools unit tests. This is the entrypoint the release workflow calls."""
import sys
import unittest
from pathlib import Path

TOOLS = Path(__file__).resolve().parent

if __name__ == "__main__":
    suite = unittest.TestLoader().discover(
        str(TOOLS), pattern="test_*.py", top_level_dir=str(TOOLS))
    result = unittest.TextTestRunner(verbosity=2).run(suite)
    sys.exit(0 if result.wasSuccessful() else 1)
