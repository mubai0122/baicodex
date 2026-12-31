#!/usr/bin/env python3
"""Scans the settings sources and emits a page id to resource id index.

The index is what the settings search reads, so its coverage decides what is findable.
The previous version only followed one level of top level function calls, which meant
everything reached through objects, lambdas, reused helper composables or local vals was
dropped. This version resolves identifiers by name and file, follows qualified object
calls, treats block val assignments as functions, and finally hands any leftover string of
an already visited file to the page that visited that file the most.
"""
import io
import os
import re
import sys
import glob
from collections import defaultdict

BASE = sys.argv[1] if len(sys.argv) > 1 else os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRCS = [BASE + "/app/src/main/kotlin/b/ai/ui/screen/settings",
        BASE + "/app/src/main/kotlin/b/ai/ui/screen/stat"]
SRC = SRCS[0]
OUT = SRC + "/core/SeTextIndex.kt"
# The page dispatch lives in SeBody.kt since the settings pages moved there, scan both files
# so the index never silently collapses to one page again.
DISPATCH = [SRC + "/core/SettingsScreen.kt", SRC + "/core/SeBody.kt"]

FUN_RE = re.compile(r"\bfun\s+(?:<[^>]*>\s*)?(?:[A-Za-z0-9_.]+\.)?([A-Za-z0-9_]+)\s*\(")
OBJ_RE = re.compile(r"\b(?:object|class)\s+([A-Za-z0-9_]+)\b")
VAL_RE = re.compile(r"\bval\s+([A-Za-z0-9_]+)\s*(?::[^=\n]+)?=\s*")
RES_RE = re.compile(r"R\.string\.([A-Za-z0-9_]+)")
CALL_RE = re.compile(r"(?<![A-Za-z0-9_.])([A-Za-z0-9_]+)\s*\(")
QUAL_RE = re.compile(r"(?<![A-Za-z0-9_.])([A-Za-z0-9_]+)\.([A-Za-z0-9_]+)\s*\(")
DISPATCH_RE = re.compile(r'"([a-z_0-9]+)"\s*->\s*(?:\w+\()?\s*([A-Za-z0-9_]+)\s*\(')
SKIP_FUN = {"item", "seCatHome", "seChildren", "forEachIndexed", "forEach"}

# Format templates such as %1$s are never rendered as plain text, indexing them only
# pollutes the search results, so the generator drops them at write time.
FMT_ARG = re.compile(r"%\d*\$?[sdfxXo]|%%")
STR_RES = re.compile(r"<string\b[^>]*\bname=\"([A-Za-z0-9_.]+)\"[^>]*>(.*?)</string>", re.S)


def format_names():
    """Names of resources whose value carries a format placeholder."""
    names = set()
    pat = BASE + "/app/src/main/res/values*/strings.xml"
    for path in glob.glob(pat):
        s = io.open(path, encoding="utf-8").read()
        for m in STR_RES.finditer(s):
            if FMT_ARG.search(m.group(2)):
                names.add(m.group(1))
    return names

# Files whose composables only open from a settings entry, mapped to the page owning them.
# Without this the search would never reach dialog chips such as the a11y steps or the
# sub agent preset sheet.
DIALOG_OWNER = {
    "A2aPanel.kt": "ext_link",
    "Tasks.kt": "ext_auto",
    "NotiTrigger.kt": "ext_auto",
    "A11yAutoUi.kt": "chat_perm",
    "A11ySetupUi.kt": "chat_perm",
    "MemorySheet.kt": "model_mem",
    "MirrorPicker.kt": "ext_linux",
    "ModelPickSheet.kt": "model_subagent",
    "WorkspaceScreen.kt": "ext_ws",
    "PinDialog.kt": "chat_session",
}

# Files outside the scanned settings tree whose strings a settings page still renders through a
# registry. The render tier picker resolves its labels from the device model registry, so without
# this the tier names and descriptions never reach the page that shows them.
EXTRA_OWNER = {
    "/app/src/main/kotlin/b/ai/device/model/GlbEngine.kt": "ui_md",
}


def block_of(text, start):
    """Brace matching from the first opening brace after start, empty when there is none."""
    i = text.find("{", start)
    if i < 0:
        return ""
    depth = 0
    for j in range(i, len(text)):
        c = text[j]
        if c == "{":
            depth += 1
        elif c == "}":
            depth -= 1
            if depth == 0:
                return text[i:j + 1]
    return text[i:]


def collect(paths):
    """Index every function, block val and object member reachable by simple name."""
    per_file, qual, by_name = {}, {}, defaultdict(list)
    for p in paths:
        s = io.open(p, encoding="utf-8").read()
        fns = {}
        for m in FUN_RE.finditer(s):
            b = block_of(s, m.end())
            if b and (m.group(1) not in fns or len(b) > len(fns[m.group(1)])):
                fns[m.group(1)] = b
        for m in VAL_RE.finditer(s):
            if s[m.end():m.end() + 1] != "{":
                continue
            b = block_of(s, m.end())
            if b:
                fns.setdefault(m.group(1), b)
        per_file[p] = fns
        for name, body in fns.items():
            by_name[name].append((p, body))
        for m in OBJ_RE.finditer(s):
            ob = block_of(s, m.end())
            if not ob:
                continue
            owner = m.group(1)
            for fm in FUN_RE.finditer(ob):
                fb = block_of(ob, fm.end())
                if fb:
                    qual.setdefault(owner + "." + fm.group(1), (p, fb))
    return per_file, qual, by_name


def resolve(name, cur, per_file, by_name):
    """Prefer a same file match, then the only match, then the longest same directory match."""
    if name in per_file.get(cur, {}):
        return cur, per_file[cur][name]
    cand = by_name.get(name, [])
    if not cand:
        return None
    if len(cand) == 1:
        return cand[0]
    d = os.path.dirname(cur)
    same = [c for c in cand if os.path.dirname(c[0]) == d]
    return max(same or cand, key=lambda c: len(c[1]))


def texts_of(root_fn, root_file, per_file, qual, by_name, depth=14):
    """Breadth first over calls, qualified calls and object members from one page root."""
    seen, seen_res, order, visited = set(), set(), [], defaultdict(int)
    stack = [(root_file, root_fn, 0)]
    while stack:
        f, name, d = stack.pop()
        if (f, name) in seen or d > depth:
            continue
        seen.add((f, name))
        if name in qual:
            f, body = qual[name]
        else:
            body = per_file.get(f, {}).get(name, "")
        visited[f] += 1
        for m in RES_RE.finditer(body):
            r = m.group(1)
            if r not in seen_res:
                seen_res.add(r)
                order.append(r)
        if d == depth:
            continue
        for qm in QUAL_RE.finditer(body):
            qn = qm.group(1) + "." + qm.group(2)
            if qn in qual and (qual[qn][0], qn) not in seen:
                stack.append((qual[qn][0], qn, d + 1))
        for m in CALL_RE.finditer(body):
            r = resolve(m.group(1), f, per_file, by_name)
            if r and (r[0], m.group(1)) not in seen:
                stack.append((r[0], m.group(1), d + 1))
    return order, visited


def page_roots():
    roots = {}
    for path in DISPATCH:
        if not os.path.isfile(path):
            continue
        s = io.open(path, encoding="utf-8").read()
        for m in DISPATCH_RE.finditer(s):
            roots.setdefault(m.group(1), (m.group(2), path))
    return roots


HEADER = """/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:06
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
"""


def main():
    paths = sorted(set(glob.glob(SRCS[0] + "/**/*.kt", recursive=True) +
                       glob.glob(SRCS[1] + "/**/*.kt", recursive=True)))
    per_file, qual, by_name = collect(paths)
    out, owners = {}, defaultdict(lambda: defaultdict(int))
    for pid, (fn, path) in page_roots().items():
        if fn in SKIP_FUN:
            continue
        hit = resolve(fn, path, per_file, by_name)
        if not hit:
            continue
        res, visited = texts_of(fn, hit[0], per_file, qual, by_name)
        if res:
            out[pid] = res
        for f, count in visited.items():
            owners[f][pid] += count

    covered = set(r for v in out.values() for r in v)
    # Every string still unseen belongs to the page that already owns most of its file
    for f, pages in owners.items():
        if not pages:
            continue
        best = max(pages.items(), key=lambda kv: kv[1])[0]
        for r in RES_RE.findall(io.open(f, encoding="utf-8").read()):
            if r not in covered:
                out.setdefault(best, []).append(r)
                covered.add(r)
    # Dialogs and standalone screens opened from a settings entry
    for name, pid in DIALOG_OWNER.items():
        match = [p for p in paths if p.endswith("/" + name)]
        if not match or pid not in out:
            continue
        for r in RES_RE.findall(io.open(match[0], encoding="utf-8").read()):
            if r not in covered:
                out[pid].append(r)
                covered.add(r)
    # Whole files owned by one settings page, they live outside the scanned settings tree
    for suffix, pid in EXTRA_OWNER.items():
        path = BASE + suffix
        if pid not in out or not os.path.isfile(path):
            continue
        for r in RES_RE.findall(io.open(path, encoding="utf-8").read()):
            if r not in covered:
                out[pid].append(r)
                covered.add(r)
    # The hub page has no section function of its own, it renders the child entries
    hub = ["se_hub", "se_hub_mi", "se_hub_music", "se_hub_lan", "se_hub_box"]
    if "ext_hub" not in out:
        out["ext_hub"] = hub

    # Drop strings that are format templates, they are not rendered as plain searchable text
    fmt = format_names()
    if fmt:
        for pid in list(out):
            out[pid] = [r for r in out[pid] if r not in fmt]
            if not out[pid]:
                del out[pid]

    lines = [HEADER.rstrip("\n"), "",
             "/**",
             " * Generated by tools/gen_setting_index.py (Gradle task genSettingIndex), do not edit by hand.",
             " * It flattens every settings sub page into its really rendered strings so the",
             " * search can cover all of them instead of the hand written entries.",
             " */",
             "", "package b.ai.ui.screen.settings.core", "",
             "import b.ai.R", "",
             "/** Page id to the string resources that page renders (generated, full coverage) */",
             "internal val SeTextByPage: Map<String, List<Int>> = mapOf("]
    for pid in sorted(out):
        rs = ", ".join("R.string." + r for r in out[pid])
        lines.append('    "%s" to listOf(%s),' % (pid, rs))
    lines.append(")")
    lines.append("")
    io.open(OUT, "w", encoding="utf-8").write("\n".join(lines))
    total = sum(len(v) for v in out.values())
    print("pages=%d total_res=%d -> %s" % (len(out), total, OUT))
    for pid in sorted(out):
        print("  %-14s %d" % (pid, len(out[pid])))


main()