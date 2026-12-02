#!/usr/bin/env python3
"""Tests for the standard git pre-push verification gate and stamp helper."""

from __future__ import annotations

import json
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

SCRIPTS_DIR = Path(__file__).resolve().parent
sys.path.insert(0, str(SCRIPTS_DIR))

from verification_gate import ZERO_SHA, is_stamp_valid, stamp_path  # noqa: E402


class VerificationGateTest(unittest.TestCase):
    def _run_git(self, cwd: Path, *args: str) -> str:
        proc = subprocess.run(
            ["git", *args],
            cwd=cwd,
            check=True,
            text=True,
            stdout=subprocess.PIPE,
            stderr=subprocess.PIPE,
        )
        return proc.stdout.strip()

    def _run_gate(self, cwd: Path, push_stdin: str) -> subprocess.CompletedProcess[str]:
        return subprocess.run(
            [sys.executable, str(SCRIPTS_DIR / "verification_gate.py"), "--check-pre-push", "origin", "url"],
            cwd=cwd,
            input=push_stdin,
            text=True,
            stdout=subprocess.PIPE,
            stderr=subprocess.PIPE,
        )

    def _init_repo(self, root: Path, with_remote: bool = True) -> tuple[Path, str]:
        repo = root / "repo"
        if with_remote:
            remote = root / "remote.git"
            self._run_git(root, "init", "--bare", "--initial-branch=main", str(remote))
            self._run_git(root, "clone", str(remote), str(repo))
        else:
            self._run_git(root, "init", "--initial-branch=main", str(repo))
        self._run_git(repo, "config", "user.name", "Test")
        self._run_git(repo, "config", "user.email", "test@example.com")

        tracked = repo / "app" / "build.gradle.kts"
        tracked.parent.mkdir(parents=True, exist_ok=True)
        tracked.write_text("// v1\n", encoding="utf-8")
        doc = repo / "README.md"
        doc.write_text("# readme\n", encoding="utf-8")
        self._run_git(repo, "add", "app/build.gradle.kts", "README.md")
        self._run_git(repo, "commit", "-m", "initial")
        base_sha = self._run_git(repo, "rev-parse", "HEAD")
        if with_remote:
            self._run_git(repo, "push", "-u", "origin", "main")
        return repo, base_sha

    def test_allows_delete_and_docs_only_pushes_and_blocks_unverified_app_push(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            repo, base_sha = self._init_repo(Path(tmp), with_remote=True)

            # Deleting a remote branch never blocks
            del_res = self._run_gate(repo, f"(delete) {ZERO_SHA} refs/heads/topic {base_sha}\n")
            self.assertEqual(del_res.returncode, 0)

            # Doc-only commit is allowed without emulator stamp
            (repo / "README.md").write_text("# updated\n", encoding="utf-8")
            self._run_git(repo, "add", "README.md")
            self._run_git(repo, "commit", "-m", "docs")
            docs_sha = self._run_git(repo, "rev-parse", "HEAD")
            docs_res = self._run_gate(repo, f"refs/heads/main {docs_sha} refs/heads/main {base_sha}\n")
            self.assertEqual(docs_res.returncode, 0)

            # App change blocks without stamp
            (repo / "app" / "build.gradle.kts").write_text("// v2\n", encoding="utf-8")
            self._run_git(repo, "add", "app/build.gradle.kts")
            self._run_git(repo, "commit", "-m", "app")
            app_sha = self._run_git(repo, "rev-parse", "HEAD")
            blocked = self._run_gate(repo, f"refs/heads/main {app_sha} refs/heads/main {base_sha}\n")
            self.assertEqual(blocked.returncode, 1)

            # Baseline stamp allows push for the exact fingerprinted tree
            subprocess.run(
                [sys.executable, str(SCRIPTS_DIR / "verification_gate.py"), "--write-stamp", "6", "baseline"],
                cwd=repo,
                check=True,
            )
            allowed = self._run_gate(repo, f"refs/heads/main {app_sha} refs/heads/main {base_sha}\n")
            self.assertEqual(allowed.returncode, 0)

            # Further uncommitted app edits invalidate fingerprint
            (repo / "app" / "build.gradle.kts").write_text("// v3\n", encoding="utf-8")
            stale = self._run_gate(repo, f"refs/heads/main {app_sha} refs/heads/main {base_sha}\n")
            self.assertEqual(stale.returncode, 1)

    def test_no_upstream_new_branch_requires_stamp_and_rejects_expired_stamp(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            repo, sha = self._init_repo(Path(tmp), with_remote=False)

            blocked = self._run_gate(repo, f"refs/heads/main {sha} refs/heads/main {ZERO_SHA}\n")
            self.assertEqual(blocked.returncode, 1)

            subprocess.run(
                [sys.executable, str(SCRIPTS_DIR / "verification_gate.py"), "--write-stamp", "3", "full"],
                cwd=repo,
                check=True,
            )
            self.assertTrue(is_stamp_valid(repo))

            gate = stamp_path(repo)
            assert gate is not None
            payload = json.loads(gate.read_text(encoding="utf-8"))
            payload["timestamp"] = payload["timestamp"] - (25 * 60 * 60)
            gate.write_text(json.dumps(payload), encoding="utf-8")
            self.assertFalse(is_stamp_valid(repo))


if __name__ == "__main__":
    unittest.main()
