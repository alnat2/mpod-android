#!/usr/bin/env python3
"""Tests for the standard git pre-push verification gate and stamp helper."""

from __future__ import annotations

import json
import os
import shutil
import stat
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

SCRIPTS_DIR = Path(__file__).resolve().parent
sys.path.insert(0, str(SCRIPTS_DIR))

from verification_gate import (  # noqa: E402
    ZERO_SHA,
    is_stamp_valid,
    resolve_instrumentation_runner,
    stamp_path,
)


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

    def test_gate_verifies_pushed_local_sha_across_other_refs_multiple_refs_and_dirty_worktree(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            repo, base_sha = self._init_repo(Path(tmp), with_remote=True)

            # Create verified commit A on main
            (repo / "app" / "build.gradle.kts").write_text("// commit A\n", encoding="utf-8")
            self._run_git(repo, "add", "app/build.gradle.kts")
            self._run_git(repo, "commit", "-m", "commit A")
            sha_a = self._run_git(repo, "rev-parse", "HEAD")

            # Create unverified commit B on side branch exp
            self._run_git(repo, "checkout", "-b", "exp")
            (repo / "app" / "build.gradle.kts").write_text("// commit B\n", encoding="utf-8")
            self._run_git(repo, "add", "app/build.gradle.kts")
            self._run_git(repo, "commit", "-m", "commit B")
            sha_b = self._run_git(repo, "rev-parse", "HEAD")

            # Also create docs-only commit D from base_sha
            self._run_git(repo, "checkout", "-b", "docs-branch", base_sha)
            (repo / "README.md").write_text("# docs only\n", encoding="utf-8")
            self._run_git(repo, "add", "README.md")
            self._run_git(repo, "commit", "-m", "docs D")
            sha_docs = self._run_git(repo, "rev-parse", "HEAD")

            # Stamp clean checkout A on main
            self._run_git(repo, "checkout", "main")
            subprocess.run(
                [sys.executable, str(SCRIPTS_DIR / "verification_gate.py"), "--write-stamp", "6", "baseline"],
                cwd=repo,
                check=True,
            )

            # Pushing unverified exp -> main MUST block even though checkout main is stamped
            blocked_other_ref = self._run_gate(repo, f"refs/heads/exp {sha_b} refs/heads/main {base_sha}\n")
            self.assertEqual(blocked_other_ref.returncode, 1)

            # Pushing multiple refs where one ref has unverified tracked changes MUST block
            blocked_multi = self._run_gate(
                repo,
                f"refs/heads/main {sha_a} refs/heads/main {base_sha}\n"
                f"refs/heads/exp {sha_b} refs/heads/exp {ZERO_SHA}\n",
            )
            self.assertEqual(blocked_multi.returncode, 1)

            # Pushing multiple refs (verified tracked ref + docs-only ref) MUST pass
            allowed_multi = self._run_gate(
                repo,
                f"refs/heads/main {sha_a} refs/heads/main {base_sha}\n"
                f"refs/heads/docs-branch {sha_docs} refs/heads/docs-branch {base_sha}\n",
            )
            self.assertEqual(allowed_multi.returncode, 0)

            # Stamping dirty C then pushing commit B without dirty C MUST block
            (repo / "app" / "build.gradle.kts").write_text("// dirty C\n", encoding="utf-8")
            subprocess.run(
                [sys.executable, str(SCRIPTS_DIR / "verification_gate.py"), "--write-stamp", "6", "baseline"],
                cwd=repo,
                check=True,
            )
            self.assertEqual(
                self._run_gate(repo, f"refs/heads/main {sha_a} refs/heads/main {base_sha}\n").returncode,
                1,
            )
            self.assertEqual(
                self._run_gate(repo, f"refs/heads/exp {sha_b} refs/heads/main {base_sha}\n").returncode,
                1,
            )
            # Empty stdin fallback with dirty tracked files MUST also block
            self.assertEqual(self._run_gate(repo, "").returncode, 1)

    def test_resolve_instrumentation_runner_selects_target_package_only(self) -> None:
        pm_with_legacy_and_current = "\n".join([
            "instrumentation:com.example.mpod.test/androidx.test.runner.AndroidJUnitRunner (target=com.example.mpod)",
            "instrumentation:com.prod.mpod.test.test/androidx.test.runner.AndroidJUnitRunner (target=com.prod.mpod.test)",
        ])
        self.assertEqual(
            resolve_instrumentation_runner(pm_with_legacy_and_current),
            "com.prod.mpod.test.test/androidx.test.runner.AndroidJUnitRunner",
        )

        legacy_only = "instrumentation:com.example.mpod.test/androidx.test.runner.AndroidJUnitRunner (target=com.example.mpod)"
        with self.assertRaises(ValueError):
            resolve_instrumentation_runner(legacy_only)

        duplicate_target = "\n".join([
            "instrumentation:com.prod.mpod.test.test/androidx.test.runner.AndroidJUnitRunner (target=com.prod.mpod.test)",
            "instrumentation:com.prod.mpod.test.alt/androidx.test.runner.AndroidJUnitRunner (target=com.prod.mpod.test)",
        ])
        with self.assertRaises(ValueError):
            resolve_instrumentation_runner(duplicate_target)

    def test_run_emulator_tests_sh_rejects_mid_run_edits_and_selects_target_runner(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            tmp_path = Path(tmp)
            repo, _ = self._init_repo(tmp_path, with_remote=False)
            (repo / "scripts").mkdir(parents=True, exist_ok=True)
            shutil.copy2(SCRIPTS_DIR / "verification_gate.py", repo / "scripts" / "verification_gate.py")
            shutil.copy2(SCRIPTS_DIR / "run-emulator-tests.sh", repo / "scripts" / "run-emulator-tests.sh")

            bin_dir = tmp_path / "bin"
            bin_dir.mkdir(parents=True, exist_ok=True)
            gradle_stub = repo / "gradlew"
            gradle_stub.write_text(
                "#!/usr/bin/env bash\n"
                "mkdir -p app/build/outputs/apk/debug app/build/outputs/apk/androidTest/debug\n"
                ": > app/build/outputs/apk/debug/app-debug.apk\n"
                ": > app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk\n",
                encoding="utf-8",
            )
            gradle_stub.chmod(gradle_stub.stat().st_mode | stat.S_IXUSR)

            mutate_marker = tmp_path / "mutate_during_instrument"
            instrument_log = tmp_path / "instrument.log"
            adb_stub = bin_dir / "adb"
            adb_stub.write_text(
                "#!/usr/bin/env bash\n"
                "if [[ \"$1\" == \"devices\" ]]; then\n"
                "  printf 'List of devices attached\\nemulator-5554\\tdevice\\n'\n"
                "  exit 0\n"
                "fi\n"
                "if [[ \"$1\" == \"-s\" ]]; then shift 2; fi\n"
                "case \"$1\" in\n"
                "  get-state) echo 'device' ;;\n"
                "  install) exit 0 ;;\n"
                "  shell)\n"
                "    shift\n"
                "    if [[ \"$1\" == \"pm\" && \"$2\" == \"list\" ]]; then\n"
                "      echo 'instrumentation:com.example.mpod.test/androidx.test.runner.AndroidJUnitRunner (target=com.example.mpod)'\n"
                "      echo 'instrumentation:com.prod.mpod.test.test/androidx.test.runner.AndroidJUnitRunner (target=com.prod.mpod.test)'\n"
                "    elif [[ \"$1\" == \"am\" && \"$2\" == \"instrument\" ]]; then\n"
                f"      echo \"$*\" >> {json.dumps(str(instrument_log))}\n"
                f"      if [[ -f {json.dumps(str(mutate_marker))} ]]; then\n"
                "        echo '// edited mid-run' >> app/build.gradle.kts\n"
                "      fi\n"
                "      echo 'OK (6 tests)'\n"
                "    fi\n"
                "    ;;\n"
                "esac\n",
                encoding="utf-8",
            )
            adb_stub.chmod(adb_stub.stat().st_mode | stat.S_IXUSR)

            env = os.environ.copy()
            env["PATH"] = f"{bin_dir}:{env['PATH']}"

            # 1) Clean run picks com.prod.mpod.test.test runner (not legacy com.example.mpod) and writes stamp
            ok_run = subprocess.run(
                ["bash", "scripts/run-emulator-tests.sh", "--baseline"],
                cwd=repo,
                env=env,
                text=True,
                stdout=subprocess.PIPE,
                stderr=subprocess.PIPE,
            )
            self.assertEqual(ok_run.returncode, 0, ok_run.stderr)
            self.assertIn("com.prod.mpod.test.test/androidx.test.runner.AndroidJUnitRunner", instrument_log.read_text())
            self.assertTrue(is_stamp_valid(repo))

            # 2) Editing tracked file during am instrument MUST fail and MUST NOT overwrite/write valid stamp
            gate = stamp_path(repo)
            assert gate is not None
            gate.unlink()
            mutate_marker.write_text("1", encoding="utf-8")
            toctou_run = subprocess.run(
                ["bash", "scripts/run-emulator-tests.sh", "--baseline"],
                cwd=repo,
                env=env,
                text=True,
                stdout=subprocess.PIPE,
                stderr=subprocess.PIPE,
            )
            self.assertNotEqual(toctou_run.returncode, 0)
            self.assertFalse(gate.exists())


if __name__ == "__main__":
    unittest.main()
