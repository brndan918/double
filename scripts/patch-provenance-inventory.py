#!/usr/bin/env python3
"""Mechanical provenance inventory for Double's feature-patch series.

For every patch this reads the complete mail header (the lines before the first diff) and
extracts what the patch itself declares:
  - author        the From: line
  - licence       the first License:, Licensed under:, or Original license: declaration
  - upstream      "As part of:" and "Original project:" lines
  - urls          every http(s) URL in the header window
  - revisions     40-character hexadecimal commit IDs in the header window

It then assigns a status using only those declarations:
  attributed         licence and an upstream project or non-license URL are declared
  licence-only       licence declared, no upstream project
  upstream-only      upstream project or URL declared, no licence
  undeclared         no licence, upstream, or URL in the header window

This is an inventory for human review, not a licence or compliance verdict. A
declared licence can be wrong, and an undeclared patch can still be properly
derived. Each row needs its source checked against the upstream revision.
"""

import argparse
import csv
import os
import re
import sys

SERIES = [
    ("leaf-api paper-api", "leaf-api/paper-patches/features"),
    ("leaf-server minecraft", "leaf-server/minecraft-patches/features"),
    ("leaf-server paper-server", "leaf-server/paper-patches/features"),
]

URL_RE = re.compile(r"https?://[^\s)>\"']+")
LICENSE_URL_RE = re.compile(
    r"(?:gnu\.org/licenses|opensource\.org/licenses|apache\.org/licenses|mozilla\.org/MPL|fsf\.org)",
    re.IGNORECASE,
)
HEX40_RE = re.compile(r"\b[0-9a-f]{40}\b")
PLACEHOLDER_ID = "0" * 40
LICENSE_RE = re.compile(
    r"^(?:(?:Original license|License|Licensed under):\s*(.+?)|"
    r"(Licensed under\s+.+?))\s*$",
    re.IGNORECASE,
)
FROM_RE = re.compile(r"^From:\s*(.+?)\s*$")
UPSTREAM_RE = re.compile(r"^(?:As part of|Original project):\s*(.+?)\s*$", re.IGNORECASE)


def header_lines(path):
    with open(path, encoding="utf-8", errors="replace") as f:
        lines = []
        for line in f:
            line = line.rstrip("\r\n")
            if line.startswith("diff --git "):
                break
            lines.append(line)
    return lines


def describe(path):
    lines = header_lines(path)
    author = licence = ""
    upstream = []
    urls = []
    source_urls = []
    revisions = []
    for line in lines:
        if not author:
            m = FROM_RE.match(line)
            if m:
                author = m.group(1)
        if not licence:
            m = LICENSE_RE.match(line)
            if m:
                licence = m.group(1) or m.group(2)
        m = UPSTREAM_RE.match(line)
        if m:
            upstream.append(m.group(1))
        for u in URL_RE.findall(line):
            if u not in urls:
                urls.append(u)
            if not LICENSE_URL_RE.search(u) and u not in source_urls:
                source_urls.append(u)
        for h in HEX40_RE.findall(line):
            if h == PLACEHOLDER_ID:
                continue  # format-patch writes an all-zero commit ID in every From: line
            if h not in revisions:
                revisions.append(h)
    if licence and (upstream or source_urls):
        status = "attributed"
    elif licence:
        status = "licence-only"
    elif upstream or urls:
        status = "upstream-only"
    else:
        status = "undeclared"
    return {
        "author": author,
        "licence": licence,
        "upstream": " | ".join(upstream),
        "urls": " ".join(urls),
        "revisions": " ".join(revisions),
        "status": status,
    }


def inventory(repo):
    rows = []
    for series, rel in SERIES:
        full = os.path.join(repo, rel)
        for name in sorted(n for n in os.listdir(full) if n.endswith(".patch")):
            info = describe(os.path.join(full, name))
            rows.append({"series": series, "patch": name, **info})
    return rows


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--repo", default=".", help="double-core root (default: current directory)")
    ap.add_argument("--csv", help="write the inventory to this CSV path (default: stdout)")
    args = ap.parse_args()

    rows = inventory(args.repo)
    fields = ["series", "patch", "status", "licence", "upstream", "author", "urls", "revisions"]
    if args.csv:
        with open(args.csv, "w", encoding="utf-8", newline="") as f:
            w = csv.DictWriter(f, fieldnames=fields, lineterminator="\n")
            w.writeheader()
            w.writerows({k: r[k] for k in fields} for r in rows)
    else:
        w = csv.DictWriter(sys.stdout, fieldnames=fields, lineterminator="\n")
        w.writeheader()
        w.writerows({k: r[k] for k in fields} for r in rows)

    counts = {}
    for r in rows:
        key = (r["series"], r["status"])
        counts[key] = counts.get(key, 0) + 1
    summary = sys.stderr
    summary.write("status counts:\n")
    for series, _ in SERIES:
        parts = []
        for status in ("attributed", "licence-only", "upstream-only", "undeclared"):
            parts.append(f"{status}={counts.get((series, status), 0)}")
        summary.write(f"  {series}: " + ", ".join(parts) + "\n")
    return 0


if __name__ == "__main__":
    sys.exit(main())
