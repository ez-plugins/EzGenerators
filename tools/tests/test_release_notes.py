import unittest

from tools.release_notes import extract_notes


class ReleaseNotesTest(unittest.TestCase):
    def test_extracts_only_requested_section(self):
        changelog = "# Changelog\n## [Unreleased]\nDraft\n## [1.2.3] - 2026-01-01\n### Added\n- Feature\n## [1.2.2]\nOld\n"
        self.assertEqual(extract_notes(changelog, "1.2.3"), "### Added\n- Feature\n")

    def test_rejects_missing_duplicate_empty_and_invalid_versions(self):
        for changelog, version in [
            ("## [1.2.3]\n", "1.2.3"),
            ("## [1.2.3]\nA\n## [1.2.3]\nB", "1.2.3"),
            ("## [1.2.4]\nA", "1.2.3"),
            ("## [Unreleased]\nA", "Unreleased"),
            ("## [1.2.3]\nA", "01.2.3"),
        ]:
            with self.subTest(version=version, changelog=changelog):
                with self.assertRaises(ValueError):
                    extract_notes(changelog, version)


if __name__ == "__main__":
    unittest.main()
