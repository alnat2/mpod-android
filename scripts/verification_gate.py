#!/usr/bin/env python3
"""Standard git pre-push verification gate and E2E stamp helper."""

from __future__ import annotations

import hashlib
import json
import subprocess
import sys
import time
from pathlib import Path

GATE_MAX_AGE_SECONDS = 24 * 60 * 60
ZERO_SHA = "0" * 40
VALID_SCOPES = {"full", "baseline"}
TRACKED_PATHS = (
    "app/src",
    "app/build.gradle.kts",
    "gradle/libs.versions.toml",
    "app/proguard-rules.pro",
)


def run_git(repo_root: Path, *args: str) -> subprocess.CompletedProcess[str]:
    return subprocess.run(
        ["git", *args],
        cwd=str(repo_root),
        stdout=subprocess.PIPE,
        stderr=subprocess.PIPE,
        text=True,
        check=False,
    )


def resolve_repo_root(start_dir: str | None = None) -> Path | None:
    candidate = start_dir if (start_dir and Path(start_dir).is_dir()) else str(Path(__file__).resolve().parents[1])
    res = subprocess.run(
        ["git", "rev-parse", "--show-toplevel"],
        cwd=candidate,
        stdout=subprocess.PIPE,
        stderr=subprocess.PIPE,
        text=True,
        check=False,
    )
    if res.returncode == 0:
        return Path(res.stdout.strip())
    return None


def stamp_path(repo_root: Path) -> Path | None:
    res = run_git(repo_root, "rev-parse", "--git-common-dir")
    if res.returncode != 0:
        return None
    git_dir = Path(res.stdout.strip())
    if not git_dir.is_absolute():
        git_dir = repo_root / git_dir
    return git_dir / ".mpod_e2e_verified"


def compute_app_fingerprint(repo_root: Path) -> str:
    res = subprocess.run(
        [
            "git",
            "ls-files",
            "-z",
            "--cached",
            "--others",
            "--exclude-standard",
            "--",
            *TRACKED_PATHS,
        ],
        cwd=str(repo_root),
        stdout=subprocess.PIPE,
        stderr=subprocess.PIPE,
        check=False,
    )
    if res.returncode != 0:
        return ""
    paths = sorted(p.decode("utf-8", errors="replace") for p in res.stdout.split(b"\x00") if p)
    digest = hashlib.sha256()
    for rel in paths:
        file_path = repo_root / rel
        if file_path.is_file():
            digest.update(rel.encode("utf-8"))
            digest.update(b"\x00")
            digest.update(file_path.read_bytes())
            digest.update(b"\x00")
    return digest.hexdigest()


def _fallback_base_ref(repo_root: Path) -> str | None:
    for ref in ("@{upstream}", "origin/main", "origin/master"):
        check = run_git(repo_root, "rev-parse", "--verify", "--quiet", ref)
        if check.returncode == 0:
            return ref
    return None


def pushed_refs_have_tracked_changes(repo_root: Path, push_lines: list[str]) -> bool:
    updates = []
    for raw in push_lines:
        parts = raw.strip().split()
        if len(parts) >= 4:
            updates.append((parts[0], parts[1], parts[2], parts[3]))
    if not updates:
        base_ref = _fallback_base_ref(repo_root)
        if not base_ref:
            return True
        diff = run_git(repo_root, "diff", "--name-only", f"{base_ref}..HEAD", "--", *TRACKED_PATHS)
        return diff.returncode != 0 or bool(diff.stdout.strip())

    non_delete = [u for u in updates if u[1] != ZERO_SHA]
    if not non_delete:
        return False

    for _, local_sha, _, remote_sha in non_delete:
        base = remote_sha if remote_sha != ZERO_SHA else _fallback_base_ref(repo_root)
        if not base:
            return True
        diff = run_git(repo_root, "diff", "--name-only", f"{base}..{local_sha}", "--", *TRACKED_PATHS)
        if diff.returncode != 0 or diff.stdout.strip():
            return True
    return False


def is_stamp_valid(repo_root: Path, now: int | None = None) -> bool:
    gate_file = stamp_path(repo_root)
    expected_fp = compute_app_fingerprint(repo_root)
    if not gate_file or not gate_file.is_file() or not expected_fp:
        return False
    current_time = int(time.time()) if now is None else now
    try:
        data = json.loads(gate_file.read_text(encoding="utf-8"))
        if not isinstance(data, dict):
            return False
        age = current_time - int(data.get("timestamp", 0))
        return (
            data.get("runner") == "run-emulator-tests.sh"
            and data.get("scope", "full") in VALID_SCOPES
            and int(data.get("testCount", 0)) > 0
            and data.get("fingerprint") == expected_fp
            and 0 <= age <= GATE_MAX_AGE_SECONDS
        )
    except (OSError, ValueError, TypeError):
        return False


def write_stamp(repo_root: Path, test_count: int, scope: str = "full") -> None:
    if test_count <= 0:
        raise ValueError("test_count must be > 0")
    if scope not in VALID_SCOPES:
        raise ValueError(f"Unsupported scope: {scope}")
    gate_file = stamp_path(repo_root)
    fingerprint = compute_app_fingerprint(repo_root)
    if not gate_file or not fingerprint:
        raise RuntimeError("Unable to compute verification gate stamp")
    gate_file.write_text(
        json.dumps(
            {
                "runner": "run-emulator-tests.sh",
                "scope": scope,
                "fingerprint": fingerprint,
                "timestamp": int(time.time()),
                "testCount": test_count,
            }
        ),
        encoding="utf-8",
    )


def main() -> int:
    repo_root = resolve_repo_root(str(Path.cwd()))
    if not repo_root:
        print("Verification gate error: not inside a git repository.", file=sys.stderr)
        return 1

    if len(sys.argv) in {3, 4} and sys.argv[1] == "--write-stamp":
        scope = sys.argv[3] if len(sys.argv) == 4 else "full"
        write_stamp(repo_root, int(sys.argv[2]), scope=scope)
        return 0

    if len(sys.argv) >= 2 and sys.argv[1] == "--check-pre-push":
        push_lines = [line for line in sys.stdin.read().splitlines() if line.strip()]
        if not pushed_refs_have_tracked_changes(repo_root, push_lines):
            return 0
        if is_stamp_valid(repo_root):
            return 0
        print(
            "Verification gate blocked git push: app/src, app/build.gradle.kts, "
            "gradle/libs.versions.toml, or app/proguard-rules.pro has unverified changes.\n"
            "Run `./scripts/run-emulator-tests.sh --baseline` (or `./scripts/run-emulator-tests.sh`) "
            "against a connected emulator first (see .agents/skills/android-verification/SKILL.md).",
            file=sys.stderr,
        )
        return 1

    print(f"Usage: {sys.argv[0]} [--write-stamp <count> [full|baseline] | --check-pre-push]", file=sys.stderr)
    return 2


if __name__ == "__main__":
    sys.exit(main())
