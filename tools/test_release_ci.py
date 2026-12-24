import os
import sys
import unittest
from pathlib import Path
from unittest.mock import patch

with patch.object(sys, "path", [str(Path(__file__).resolve().parents[1] / ".github" / "scripts"), *sys.path]):
    import release_ci


class ReleaseVersionTest(unittest.TestCase):
    def test_beta_numbers_are_numeric_and_local_to_the_target_version(self):
        tags = {
            "v1.9.0": "stable",
            "v1.9.1-beta.9": "previous",
            "v1.9.1-beta.10": "current",
            "v1.9.1-beta.011": "invalid",
            "v1.9.1-beta12": "legacy",
            "v1.10.0-beta.20": "other",
        }
        self.assertEqual(release_ci.beta_tag("1.9.0", "new", tags, {}), "v1.9.1-beta.11")
        self.assertEqual(release_ci.beta_tag("1.9.0", "previous", tags, {}), "v1.9.1-beta.9")
        self.assertEqual(release_ci.beta_tag("2.0.0", "new", tags, {}), "v2.0.0-beta.1")

    def test_beta_numbers_include_published_releases_without_a_tag(self):
        releases = {
            "v1.9.0": {"draft": False, "prerelease": False},
            "v1.9.1-beta.9": {"draft": False, "prerelease": True},
        }
        self.assertEqual(release_ci.beta_tag("1.9.0", "new", {}, releases), "v1.9.1-beta.10")

    def test_beta_cleanup_preserves_newest_numbers_and_unrelated_tags(self):
        releases = [
            {"tag_name": f"v1.9.1-beta.{n}", "prerelease": True, "id": n}
            for n in (8, 9, 10)
        ]
        releases.append({"tag_name": "v1.9.1-beta7", "prerelease": True, "id": 7})
        self.assertEqual(
            release_ci.select_obsolete_betas(releases, "v1.9.1-beta.11", "beta"),
            [(8, "v1.9.1-beta.8")],
        )
        obsolete = release_ci.select_obsolete_betas(releases, "v1.10.0", "release")
        self.assertEqual({item[0] for item in obsolete}, {8, 9, 10})

    def test_stable_release_cannot_move_backwards_or_retarget_an_existing_tag(self):
        releases = {
            "v1.9.0": {"tag_name": "v1.9.0", "draft": False, "prerelease": False},
            "v2.0.0": {"tag_name": "v2.0.0", "draft": True, "prerelease": False},
            "v3.0.0": {"tag_name": "v3.0.0", "draft": False, "prerelease": True},
        }

        def check(version, sha="target"):
            tag = f"v{version}"
            plan = {"channel": "release", "version": version, "tag": tag, "sha": "target"}
            with patch.dict(os.environ, GITHUB_EVENT_NAME="push", GITHUB_REF=f"refs/tags/{tag}"):
                release_ci.check_tag({tag: sha}, releases, plan)

        check("1.10.0")
        check("1.9.0")
        with self.assertRaisesRegex(ValueError, "newer"):
            check("1.8.10")
        with self.assertRaisesRegex(ValueError, "points to"):
            check("1.9.0", "different")
