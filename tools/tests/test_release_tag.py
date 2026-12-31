import subprocess
import sys
import unittest
from pathlib import Path


class ReleaseTagTest(unittest.TestCase):
    def run_tag(self, value):
        script = Path(__file__).resolve().parents[1] / "release_tag.py"
        return subprocess.run([sys.executable, str(script), value], text=True, capture_output=True)

    def test_normalizes_version_and_tag(self):
        for value in ("1.0.2", "v1.0.2"):
            with self.subTest(value=value):
                result = self.run_tag(value)
                self.assertEqual(result.returncode, 0)
                self.assertEqual(result.stdout.strip(), "v1.0.2")

    def test_rejects_invalid_versions(self):
        for value in ("01.0.2", "1.0", "1.0.2-rc1", "vv1.0.2", "1.0.2\nother"):
            with self.subTest(value=value):
                result = self.run_tag(value)
                self.assertNotEqual(result.returncode, 0)
                self.assertEqual(result.stdout, "")


if __name__ == "__main__":
    unittest.main()
