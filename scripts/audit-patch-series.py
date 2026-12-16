#!/usr/bin/env python3
"""Audit Double's ordered feature-patch series without applying them.

Checks, per series:
  1. Sequence: numeric prefixes are duplicate-free and gap-free from 0001.
  2. Header: each patch has From/Subject lines (mail-style, as produced by format-patch).
  3. Structure: every hunk's line counts match its @@ header, so truncated or
     hand-edited patches are caught even without git.
  4. Targets: modified and renamed paths exist in the applied source tree; deleted
     paths do not. Mismatches are listed for review rather than failing the audit,
     because a later patch may legitimately change a file again.
  5. Attribution: patches whose mail header carries a recognized license declaration,
     and patches with any recognized origin keyword. This is an inventory, not a
     license verdict.

Exit status is 1 if sequence, header, or structure checks fail; otherwise 0.
"""

import argparse
import os
import re
import sys

HUNK_RE = re.compile(r"^@@ -(\d+)(?:,(\d+))? \+(\d+)(?:,(\d+))? @@")
DIFF_RE = re.compile(r"^diff --git a/(\S+) b/(\S+)")
SEQ_RE = re.compile(r"^(\d{4})-.+\.patch$")
ORIGIN_RE = re.compile(
    r"\b(Pufferfish|Purpur|Leaves?|Lithium|C2ME|FerriteCore|Paper|Gale|Sakura|Luminol|Moonrise|Folia|Spigot|CraftBukkit)\b"
)
LICENSE_RE = re.compile(
    r"^(?:Original license|License|Licensed under)(?:\s*:|\s+)",
    re.IGNORECASE,
)

# Each series: (name, patch dir, applied-source root that its diff paths are relative to).
SERIES = [
    ("leaf-api paper-api", "leaf-api/paper-patches/features", "paper-api"),
    ("leaf-server minecraft", "leaf-server/minecraft-patches/features", "leaf-server/src/minecraft/java"),
    ("leaf-server paper-server", "leaf-server/paper-patches/features", "paper-server"),
]


def check_sequence(names):
    problems = []
    seqs = []
    for name in names:
        m = SEQ_RE.match(name)
        if not m:
            problems.append(f"unnumbered patch name: {name}")
            continue
        seqs.append(int(m.group(1)))
    seen = set()
    for s in seqs:
        if s in seen:
            problems.append(f"duplicate sequence {s:04d}")
        seen.add(s)
    if seqs:
        missing = sorted(set(range(1, max(seqs) + 1)) - seen)
        if missing:
            problems.append("gaps: " + ", ".join(f"{m:04d}" for m in missing[:20]) + (" ..." if len(missing) > 20 else ""))
    return problems


def check_hunks(lines):
    """Return (problems, file_entries). Each file entry is (old_path, new_path, kind)."""
    problems = []
    files = []
    i = 0
    current = None
    while i < len(lines):
        line = lines[i]
        dm = DIFF_RE.match(line)
        if dm:
            current = (dm.group(1), dm.group(2), "modified")
            files.append(current)
            i += 1
            continue
        if line.startswith("new file mode") and files:
            files[-1] = (files[-1][0], files[-1][1], "new")
            i += 1
            continue
        if line.startswith("deleted file mode") and files:
            files[-1] = (files[-1][0], files[-1][1], "deleted")
            i += 1
            continue
        if line.startswith("rename to ") and files:
            files[-1] = (files[-1][0], line[len("rename to "):], "renamed")
            i += 1
            continue
        hm = HUNK_RE.match(line)
        if hm:
            old_count = int(hm.group(2)) if hm.group(2) is not None else 1
            new_count = int(hm.group(4)) if hm.group(4) is not None else 1
            old_seen = new_seen = 0
            i += 1
            while i < len(lines) and (old_seen < old_count or new_seen < new_count):
                body = lines[i]
                if body.startswith("\\"):
                    i += 1
                    continue
                if body.startswith("+"):
                    new_seen += 1
                elif body.startswith("-"):
                    old_seen += 1
                elif body.startswith(" ") or body == "":
                    old_seen += 1
                    new_seen += 1
                else:
                    break
                i += 1
            if old_seen != old_count or new_seen != new_count:
                target = current[1] if current else "?"
                problems.append(
                    f"hunk count mismatch in {target}: expected -{old_count}/+{new_count}, "
                    f"got -{old_seen}/+{new_seen} near line {i}"
                )
            continue
        i += 1
    return problems, files


def audit_patch(path):
    with open(path, encoding="utf-8", errors="replace") as f:
        raw = f.read()
    lines = raw.split("\n")
    header = []
    for line in lines:
        if line.startswith("diff --git "):
            break
        header.append(line)
    issues = []
    if not any(l.startswith("From:") for l in lines[:10]):
        issues.append("missing From: header")
    if not any(l.startswith("Subject:") for l in lines[:10]):
        issues.append("missing Subject: header")
    hunk_problems, files = check_hunks(lines)
    issues.extend(hunk_problems)
    has_license = any(LICENSE_RE.search(l) for l in header)
    has_origin = any(ORIGIN_RE.search(l) for l in header)
    return {
        "issues": issues,
        "files": files,
        "has_license": has_license,
        "has_origin": has_origin,
    }


def audit_series(repo, rel_dir, applied_root):
    report = {"dir": rel_dir, "patches": 0, "issues": [], "missing_targets": [], "new_files": 0,
              "deleted_files": 0, "present_after_delete": [],
              "license_marked": 0, "origin_marked": 0, "unmarked": 0, "seq_problems": []}
    full = os.path.join(repo, rel_dir)
    names = sorted(n for n in os.listdir(full) if n.endswith(".patch"))
    report["patches"] = len(names)
    report["seq_problems"] = check_sequence(names)
    for name in names:
        info = audit_patch(os.path.join(full, name))
        for issue in info["issues"]:
            report["issues"].append(f"{name}: {issue}")
        for old, new, kind in info["files"]:
            target = os.path.join(repo, applied_root, new)
            present = os.path.exists(target)
            if kind == "new":
                report["new_files"] += 1
            elif kind == "deleted":
                report["deleted_files"] += 1
                if present:
                    report["present_after_delete"].append(f"{name}: {new}")
            else:  # modified or renamed: the target must exist in the applied tree
                if not present:
                    report["missing_targets"].append(f"{name}: {new}")
        if info["has_license"]:
            report["license_marked"] += 1
        elif info["has_origin"]:
            report["origin_marked"] += 1
        else:
            report["unmarked"] += 1
    return report


def render(reports):
    out = ["# Patch series audit", ""]
    failed = False
    for r in reports:
        out.append(f"## {r['dir']}")
        out.append("")
        out.append(f"- patches: {r['patches']}")
        out.append(f"- new-file diffs: {r['new_files']}")
        out.append(f"- recognized license declaration in patch header: {r['license_marked']}")
        out.append(f"- origin keyword only (no licence line): {r['origin_marked']}")
        out.append(f"- no marker in patch header: {r['unmarked']}")
        out.append(f"- sequence problems: {len(r['seq_problems'])}")
        out.append(f"- structural issues: {len(r['issues'])}")
        out.append(f"- deleted-file diffs: {r['deleted_files']}")
        out.append(f"- modified/renamed targets not found in applied tree: {len(r['missing_targets'])}")
        out.append(f"- deleted paths still present in applied tree: {len(r['present_after_delete'])}")
        out.append("")
        for p in r["seq_problems"]:
            out.append(f"  - SEQUENCE: {p}")
        for p in r["issues"]:
            out.append(f"  - STRUCTURE: {p}")
        for p in r["missing_targets"][:50]:
            out.append(f"  - TARGET (review): {p}")
        if len(r["missing_targets"]) > 50:
            out.append(f"  - ... {len(r['missing_targets']) - 50} more")
        out.append("")
        for p in r["present_after_delete"][:50]:
            out.append(f"  - DELETED BUT PRESENT (review): {p}")
        if r["seq_problems"] or r["issues"]:
            failed = True
    return "\n".join(out) + "\n", failed


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--repo", default=".", help="double-core root (default: current directory)")
    ap.add_argument("--report", help="write a Markdown report to this path")
    args = ap.parse_args()

    reports = [audit_series(args.repo, d, root) for _, d, root in SERIES]
    text, failed = render(reports)
    sys.stdout.write(text)
    if args.report:
        with open(args.report, "w", encoding="utf-8") as f:
            f.write(text)
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
