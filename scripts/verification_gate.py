#!/usr/bin/env python3
"""Standard git pre-push verification gate and E2E stamp helper."""

from __future__ import annotations

import hashlib
import json
import os
import re
import subprocess
import sys
import time
from pathlib import Path

GATE_MAX_AGE_SECONDS = 24 * 60 * 60
ZERO_SHA = "0" * 40
DEFAULT_TEST_TARGET_APP_ID = "com.prod.mpod.test"
INSTRUMENTATION_LINE_RE = re.compile(r"^instrumentation:([^\s(]+)\s+\(target=([^)\s]+)\)\s*$")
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


def _hash_tracked_entries(entries: list[tuple[str, bytes]]) -> str:
    digest = hashlib.sha256()
    for rel, content in sorted(entries, key=lambda item: item[0]):
        digest.update(rel.encode("utf-8"))
        digest.update(b"\x00")
        digest.update(content)
        digest.update(b"\x00")
    return digest.hexdigest()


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
    entries: list[tuple[str, bytes]] = []
    for rel in paths:
        file_path = repo_root / rel
        if file_path.is_symlink():
            entries.append((rel, os.readlink(file_path).encode("utf-8")))
        elif file_path.is_file():
            entries.append((rel, file_path.read_bytes()))
    return _hash_tracked_entries(entries)


def compute_tree_fingerprint(repo_root: Path, tree_ref: str) -> str:
    ls_res = subprocess.run(
        ["git", "ls-tree", "-r", "-z", "--full-tree", tree_ref, "--", *TRACKED_PATHS],
        cwd=str(repo_root),
        stdout=subprocess.PIPE,
        stderr=subprocess.PIPE,
        check=False,
    )
    if ls_res.returncode != 0:
        return ""

    blobs: list[tuple[str, str]] = []
    for raw in ls_res.stdout.split(b"\x00"):
        if not raw:
            continue
        meta_bytes, sep, path_bytes = raw.partition(b"\t")
        if not sep:
            return ""
        meta_parts = meta_bytes.decode("utf-8", errors="strict").split()
        if len(meta_parts) >= 3 and meta_parts[1] == "blob":
            blobs.append((path_bytes.decode("utf-8", errors="replace"), meta_parts[2]))

    if not blobs:
        return _hash_tracked_entries([])

    cat_input = "".join(f"{obj_sha}\n" for _, obj_sha in blobs).encode("utf-8")
    cat_res = subprocess.run(
        ["git", "cat-file", "--batch"],
        cwd=str(repo_root),
        input=cat_input,
        stdout=subprocess.PIPE,
        stderr=subprocess.PIPE,
        check=False,
    )
    if cat_res.returncode != 0:
        return ""

    buf = cat_res.stdout
    offset = 0
    entries: list[tuple[str, bytes]] = []
    for rel, _ in blobs:
        nl = buf.find(b"\n", offset)
        if nl < 0:
            return ""
        header = buf[offset:nl].decode("utf-8", errors="strict").split()
        if len(header) != 3 or header[1] != "blob":
            return ""
        size = int(header[2])
        content_start = nl + 1
        content_end = content_start + size
        if content_end > len(buf):
            return ""
        entries.append((rel, buf[content_start:content_end]))
        offset = content_end + 1
    return _hash_tracked_entries(entries)


def _fallback_base_ref(repo_root: Path) -> str | None:
    for ref in ("@{upstream}", "origin/main", "origin/master"):
        check = run_git(repo_root, "rev-parse", "--verify", "--quiet", ref)
        if check.returncode == 0:
            return ref
    return None


def _ref_has_tracked_changes(repo_root: Path, base_ref: str | None, target_sha: str) -> bool:
    if not base_ref:
        return True
    diff = run_git(repo_root, "diff", "--name-only", f"{base_ref}..{target_sha}", "--", *TRACKED_PATHS)
    return diff.returncode != 0 or bool(diff.stdout.strip())


def pushed_refs_requiring_verification(repo_root: Path, push_lines: list[str]) -> tuple[bool, list[str]]:
    updates = []
    for raw in push_lines:
        parts = raw.strip().split()
        if len(parts) >= 4:
            updates.append((parts[0], parts[1], parts[2], parts[3]))
    if not updates:
        head = run_git(repo_root, "rev-parse", "--verify", "HEAD")
        if head.returncode != 0:
            return (True, [])
        head_sha = head.stdout.strip()
        base_ref = _fallback_base_ref(repo_root)
        uncommitted = run_git(repo_root, "status", "--porcelain", "--", *TRACKED_PATHS)
        if _ref_has_tracked_changes(repo_root, base_ref, head_sha) or (
            uncommitted.returncode != 0 or bool(uncommitted.stdout.strip())
        ):
            return (True, [head_sha])
        return (False, [])

    non_delete = [u for u in updates if u[1] != ZERO_SHA]
    if not non_delete:
        return (False, [])

    required_shas: list[str] = []
    for _, local_sha, _, remote_sha in non_delete:
        base = remote_sha if remote_sha != ZERO_SHA else _fallback_base_ref(repo_root)
        if _ref_has_tracked_changes(repo_root, base, local_sha):
            required_shas.append(local_sha)

    deduped = list(dict.fromkeys(required_shas))
    return (bool(deduped), deduped)


def pushed_refs_have_tracked_changes(repo_root: Path, push_lines: list[str]) -> bool:
    requires, _ = pushed_refs_requiring_verification(repo_root, push_lines)
    return requires


def is_stamp_valid(
    repo_root: Path,
    now: int | None = None,
    target_shas: list[str] | None = None,
) -> bool:
    gate_file = stamp_path(repo_root)
    worktree_fp = compute_app_fingerprint(repo_root)
    if not gate_file or not gate_file.is_file() or not worktree_fp:
        return False
    current_time = int(time.time()) if now is None else now
    try:
        data = json.loads(gate_file.read_text(encoding="utf-8"))
        if not isinstance(data, dict):
            return False
        age = current_time - int(data.get("timestamp", 0))
        if not (
            data.get("runner") == "run-emulator-tests.sh"
            and data.get("scope", "full") in VALID_SCOPES
            and int(data.get("testCount", 0)) > 0
            and 0 <= age <= GATE_MAX_AGE_SECONDS
        ):
            return False
        stamp_fp = data.get("fingerprint")
        if not isinstance(stamp_fp, str) or stamp_fp != worktree_fp:
            return False
        if target_shas is None:
            return True
        if not target_shas:
            return False
        return all(compute_tree_fingerprint(repo_root, sha) == stamp_fp for sha in target_shas)
    except (OSError, ValueError, TypeError):
        return False


def resolve_instrumentation_runner(
    pm_output: str,
    target_package: str = DEFAULT_TEST_TARGET_APP_ID,
) -> str:
    matches: list[str] = []
    expected_prefix = f"{target_package}."
    for raw_line in pm_output.splitlines():
        line = raw_line.replace("\r", "").strip()
        match = INSTRUMENTATION_LINE_RE.match(line)
        if not match:
            continue
        component, target = match.group(1), match.group(2)
        if (
            target == target_package
            and component.startswith(expected_prefix)
            and component.endswith("AndroidJUnitRunner")
        ):
            matches.append(component)

    if not matches:
        raise ValueError(f"No AndroidJUnitRunner found for target={target_package}.")
    if len(matches) > 1:
        raise ValueError(f"Ambiguous AndroidJUnitRunner entries for target={target_package}: {matches}")
    return matches[0]


def write_stamp(
    repo_root: Path,
    test_count: int,
    scope: str = "full",
    expected_fingerprint: str | None = None,
) -> None:
    if test_count <= 0:
        raise ValueError("test_count must be > 0")
    if scope not in VALID_SCOPES:
        raise ValueError(f"Unsupported scope: {scope}")
    gate_file = stamp_path(repo_root)
    fingerprint = compute_app_fingerprint(repo_root)
    if not gate_file or not fingerprint:
        raise RuntimeError("Unable to compute verification gate stamp")
    if expected_fingerprint is not None and fingerprint != expected_fingerprint:
        raise RuntimeError(
            "Tracked files changed during build/test execution; refusing to write verification stamp."
        )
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

    args = sys.argv[1:]
    if args == ["--print-fingerprint"]:
        fp = compute_app_fingerprint(repo_root)
        if not fp:
            print("Verification gate error: unable to compute fingerprint.", file=sys.stderr)
            return 1
        print(fp)
        return 0

    if args and args[0] == "--resolve-runner":
        target_pkg = args[1] if len(args) == 2 else DEFAULT_TEST_TARGET_APP_ID
        if len(args) > 2:
            print("Usage: verification_gate.py --resolve-runner [target_package]", file=sys.stderr)
            return 2
        try:
            print(resolve_instrumentation_runner(sys.stdin.read(), target_package=target_pkg))
            return 0
        except ValueError as exc:
            print(f"Verification gate error: {exc}", file=sys.stderr)
            return 1

    if args and args[0] == "--write-stamp":
        expected_fp: str | None = None
        positional: list[str] = []
        idx = 1
        while idx < len(args):
            if args[idx] == "--expected-fingerprint":
                if idx + 1 >= len(args):
                    print("Missing value for --expected-fingerprint", file=sys.stderr)
                    return 2
                expected_fp = args[idx + 1]
                idx += 2
            else:
                positional.append(args[idx])
                idx += 1
        if len(positional) not in {1, 2}:
            print(
                "Usage: verification_gate.py --write-stamp <count> [full|baseline] [--expected-fingerprint <sha256>]",
                file=sys.stderr,
            )
            return 2
        scope = positional[1] if len(positional) == 2 else "full"
        try:
            write_stamp(repo_root, int(positional[0]), scope=scope, expected_fingerprint=expected_fp)
            return 0
        except (ValueError, RuntimeError) as exc:
            print(f"Verification gate error: {exc}", file=sys.stderr)
            return 1

    if args and args[0] == "--check-pre-push":
        push_lines = [line for line in sys.stdin.read().splitlines() if line.strip()]
        requires_gate, target_shas = pushed_refs_requiring_verification(repo_root, push_lines)
        if not requires_gate:
            return 0
        if is_stamp_valid(repo_root, target_shas=target_shas):
            return 0
        print(
            "Verification gate blocked git push: app/src, app/build.gradle.kts, "
            "gradle/libs.versions.toml, or app/proguard-rules.pro has unverified changes "
            "for the pushed commit(s).\n"
            "Run `./scripts/run-emulator-tests.sh --baseline` (or `./scripts/run-emulator-tests.sh`) "
            "on a clean checked-out commit matching what you push (see .agents/skills/android-verification/SKILL.md).",
            file=sys.stderr,
        )
        return 1

    print(
        f"Usage: {sys.argv[0]} [--print-fingerprint | --resolve-runner [target_pkg] | "
        "--write-stamp <count> [full|baseline] [--expected-fingerprint <sha256>] | --check-pre-push]",
        file=sys.stderr,
    )
    return 2


if __name__ == "__main__":
    sys.exit(main())
