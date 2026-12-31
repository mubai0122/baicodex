# Generates the key to settings page table used by the restore defaults page.
#
# Every Cfg preference key is attributed to the settings page whose composables touch it.
# The page id is enough to label the group, the page titles are already translated, so the
# restore page needs no per key strings. Direct references win over references reached
# through shared helpers, which is what keeps haptic_switch on the gesture page.
import glob
import io
import os
import re
import sys
from collections import defaultdict

BASE = sys.argv[1] if len(sys.argv) > 1 else os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = BASE + "/app/src/main/kotlin/b/ai/ui/screen/settings"
OUT = SRC + "/about/CfgResetGroups.kt"
PATHS = sorted(
    set(
        glob.glob(SRC + "/**/*.kt", recursive=True)
        + glob.glob(BASE + "/app/src/main/kotlin/b/ai/ui/screen/stat/**/*.kt", recursive=True)
    )
)
DISPATCH = [SRC + "/core/SettingsScreen.kt", SRC + "/core/SeBody.kt"]
CFG_FILE = BASE + "/app/src/main/kotlin/b/ai/core/cfg/app/Cfg.kt"
NAV_FILE = SRC + "/core/SeNav.kt"

FUN_RE = re.compile(r"\bfun\s+(?:<[^>]*>\s*)?(?:[A-Za-z0-9_.]+\.)?([A-Za-z0-9_]+)\s*\(")
CALL_RE = re.compile(r"(?<![A-Za-z0-9_.])([A-Za-z0-9_]+)\s*\(")
QUAL_RE = re.compile(r"(?<![A-Za-z0-9_.])([A-Za-z0-9_]+)\.([A-Za-z0-9_]+)\s*\(")
DISPATCH_RE = re.compile(r'"([a-z_0-9]+)"\s*->\s*(?:\w+\()?\s*([A-Za-z0-9_]+)\s*\(')
CFG_RE = re.compile(r"Cfg\.([A-Za-z0-9_]+)")
PAGE_RE = re.compile(r'SePage\(\s*"([a-z_0-9]+)"\s*,\s*R\.string\.([A-Za-z0-9_]+)')

# Keys that are never part of a restore: credentials, files, one shot flags and bookkeeping
SKIP_EXACT = set(
    """
    api_key asr_key asr_dg_key tts_key a2a_token tavily_key ssh_pass ssh_host ssh_port ssh_user
    gh_token gh_user fb_token fb_email arch_pw_hash arch_pw_on arch_pw_policy
    system_prompt bg_img last_session_id onboarded onboard_step tos_agreed tos_sent
    join_seen join_joined join_dismissed a11y_done mig_clean ws_migrated retry_widened perm_quick
    star_shown ann_seen pet_seen pet_role_key profile_id profile_seed preset_seed persona_id
    persona_seed models_file_at models_rev models_snap skills_file_at skills_rev price_cache
    used_sec island_done island_done_sec ask_draft hint_text pl_email plg_installed
    orch_chain_on orch_dag_on orch_form retry_codes retry_custom
    """.split()
)
SKIP_PREFIX = ("__prof_", "pl_", "plg_", "profile_", "pet_role", "minimal_", "frz_", "mig_")

# Buckets the page attribution cannot reach, the owner page is known by the prefix
EXTRA_PREFIX = (("pet_", "ui_person"),)
MISC_ID = "reset_misc"

HEADER = """/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-30 00:00:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.settings.about

import b.ai.R

// One restore group: a settings page title plus the preference keys that page owns
internal data class CfgResetGroup(val id: String, val titleRes: Int, val keys: List<String>)
"""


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
                return text[i : j + 1]
    return text[i:]


def collect(paths):
    """Index every function and object member reachable by simple or qualified name."""
    per_file, qual, by_name = {}, {}, defaultdict(list)
    for p in paths:
        s = io.open(p, encoding="utf-8").read()
        fns = {}
        for m in FUN_RE.finditer(s):
            b = block_of(s, m.end())
            if b and (m.group(1) not in fns or len(b) > len(fns[m.group(1)])):
                fns[m.group(1)] = b
        per_file[p] = fns
        for name, body in fns.items():
            by_name[name].append((p, body))
        for m in re.finditer(r"\b(?:object|class)\s+([A-Za-z0-9_]+)\b", s):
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


def props_of(root_fn, root_file, per_file, qual, by_name, direct_only=False, depth=14):
    """Cfg property names read by a page, direct_only stops before any callee."""
    seen, props, stack = set(), set(), [(root_file, root_fn, 0)]
    while stack:
        f, name, d = stack.pop()
        if (f, name) in seen or d > depth:
            continue
        seen.add((f, name))
        if name in qual:
            f, body = qual[name]
        else:
            body = per_file.get(f, {}).get(name, "")
        props.update(CFG_RE.findall(body))
        if direct_only or d == depth:
            continue
        for qm in QUAL_RE.finditer(body):
            qn = qm.group(1) + "." + qm.group(2)
            if qn in qual and (qual[qn][0], qn) not in seen:
                stack.append((qual[qn][0], qn, d + 1))
        for m in CALL_RE.finditer(body):
            r = resolve(m.group(1), f, per_file, by_name)
            if r and (r[0], m.group(1)) not in seen:
                stack.append((r[0], m.group(1), d + 10))
    return props


def page_titles():
    """Ordered page id to title resource pairs, taken from the page table itself."""
    s = io.open(NAV_FILE, encoding="utf-8").read()
    return PAGE_RE.findall(s)


def cfg_keys():
    """Every preference key of Cfg plus the property that reads it."""
    s = io.open(CFG_FILE, encoding="utf-8").read()
    pat = re.compile(
        r'(?:var|val)\s+([A-Za-z0-9_]+)\s*:\s*[^\n=]+\n\s*get\(\)\s*=\s*mem\(\s*"([a-zA-Z0-9_]+)"'
    )
    prop2key = {m.group(1): m.group(2) for m in pat.finditer(s)}
    keys = sorted(set(re.findall(r'mem\("([a-zA-Z0-9_]+)"', s)))
    return keys, prop2key


def main():
    keys, prop2key = cfg_keys()
    per_file, qual, by_name = collect(PATHS)
    roots = {}
    for path in DISPATCH:
        s = io.open(path, encoding="utf-8").read()
        for m in DISPATCH_RE.finditer(s):
            roots.setdefault(m.group(1), (m.group(2), path))
    titles = page_titles()
    order = [pid for pid, _ in titles]
    title_of = dict(titles)

    direct, transit = defaultdict(set), defaultdict(set)
    for pid, (fn, path) in roots.items():
        hit = resolve(fn, path, per_file, by_name)
        if not hit:
            continue
        for props, bucket in ((props_of(fn, hit[0], per_file, qual, by_name, True), direct),
                              (props_of(fn, hit[0], per_file, qual, by_name), transit)):
            for p in props:
                k = prop2key.get(p)
                if k:
                    bucket[k].add(pid)

    def owner_of(k):
        """First page in page order that reads the key, direct references first."""
        for bucket in (direct, transit):
            hit = [p for p in order if p in bucket.get(k, ())]
            if hit:
                return hit[0]
        for prefix, page in EXTRA_PREFIX:
            if k.startswith(prefix):
                return page
        return MISC_ID

    groups = defaultdict(list)
    skipped = []
    for k in keys:
        if k in SKIP_EXACT or k.startswith(SKIP_PREFIX):
            skipped.append(k)
            continue
        groups[owner_of(k)].append(k)

    lines = [HEADER.rstrip("\n"), ""]
    lines.append("// Pickable restore groups, the key lists are generated by tools/gen_reset_groups.py")
    lines.append("internal val CfgResetGroups: List<CfgResetGroup> =")
    lines.append("    listOf(")
    for pid in order + [MISC_ID]:
        ks = sorted(groups.get(pid, []))
        if not ks:
            continue
        title = title_of.get(pid, "rs_misc_t") if pid != MISC_ID else "rs_misc_t"
        body = ", ".join('"%s"' % k for k in ks)
        lines.append(
            '        CfgResetGroup("%s", R.string.%s, listOf(%s)),' % (pid, title, body)
        )
    lines.append("    )")
    lines.append("")
    io.open(OUT, "w", encoding="utf-8").write("\n".join(lines))

    total = sum(len(v) for v in groups.values())
    print("groups=%d keys=%d skipped=%d -> %s" % (len(groups), total, len(skipped), OUT))
    for pid in order + [MISC_ID]:
        ks = groups.get(pid)
        if ks:
            print("  %-18s %3d" % (pid, len(ks)))


main()