# Generates the editable preference catalog consumed by the app_setting tool.
#
# The catalog is code generated instead of reflected on purpose: the release build runs R8 with
# an obfuscation dictionary, so locating Cfg members by property name would break in production.
# Every entry therefore carries a direct read and write lambda compiled against the real Cfg
# property, which keeps the coerceIn guards and the Vault side effects inside the setters.
#
# Only keys owned by a settings page are exported, the page ownership table comes from
# CfgResetGroups.kt so credentials, bookkeeping markers and file backed settings never enter the
# readable directory. Credentials of the Vault are emitted into a second table that can only be
# replaced, never read.
import io
import os
import re
import sys

BASE = sys.argv[1] if len(sys.argv) > 1 else os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
CFG_FILE = BASE + "/app/src/main/kotlin/b/ai/core/cfg/app/Cfg.kt"
GROUP_FILE = BASE + "/app/src/main/kotlin/b/ai/ui/screen/settings/about/CfgResetGroups.kt"
AGENT_MODE_FILE = BASE + "/app/src/main/kotlin/b/ai/core/cfg/app/AgentMode.kt"
WORK_MODE_FILE = BASE + "/app/src/main/kotlin/b/ai/core/model/chat/Model.kt"
STRINGS_FILE = BASE + "/app/src/main/res/values/strings.xml"
OUT = BASE + "/app/src/main/kotlin/b/ai/core/cfg/app/CfgCatalog.kt"

# Keys whose setter accepts a closed set of values, mirroring the validators written in Cfg.kt
VALUE_CHOICES = {
    "a11y_quiet": ["off", "guard", "isolate"],
    "orch_mode": ["full", "classic"],
    "policy_all": ["ask", "allow", "deny"],
    "tool_inject_mode": ["all", "partial", "names"],
}

# Credentials kept in the Vault: write only, never listed, never read back
SECRET_KEYS = [
    "api_key",
    "asr_dg_key",
    "asr_key",
    "a2a_token",
    "fb_token",
    "gh_token",
    "gh_user",
    "ssh_host",
    "ssh_pass",
    "ssh_user",
    "tavily_key",
    "tts_key",
]

# Types that are stored as an id string and exposed through a typed Cfg property
ENUM_TYPES = ("WorkMode", "AgentMode")

HEADER = """/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-31 00:00:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.cfg.app

import b.ai.core.model.chat.WorkMode
"""

BODY = '''
// Storage type of one preference, drives the parsing done by the settings tool
internal enum class CfgKind { BOOL, INT, FLOAT, STRING }

// One editable preference: the stored key, the Cfg property behind it, the settings page that
// owns it, the shipped default rendered as text, the accepted values when the key is closed,
// and the typed accessors
internal class CfgEntry(
    val key: String,
    val prop: String,
    val page: String,
    val kind: CfgKind,
    val defText: String,
    val choices: List<String>,
    val read: () -> String,
    val write: (String) -> Boolean,
)

// One credential of the Vault: its value may be replaced but is never read back
internal class CfgSecret(val key: String, val prop: String, val replace: (String) -> Boolean)

// Use the round trip through Cfg so every coerceIn guard stays in charge of the range
internal fun cfgSetBool(raw: String, set: (Boolean) -> Unit): Boolean {
    val v =
        when (raw.trim().lowercase()) {
            "true", "1", "on", "yes" -> true
            "false", "0", "off", "no" -> false
            else -> return false
        }
    set(v)
    return true
}

internal fun cfgSetInt(raw: String, set: (Int) -> Unit): Boolean {
    val v = raw.trim().toIntOrNull() ?: return false
    set(v)
    return true
}

internal fun cfgSetFloat(raw: String, set: (Float) -> Unit): Boolean {
    val v = raw.trim().toFloatOrNull() ?: return false
    set(v)
    return true
}

internal fun cfgSetStr(raw: String, set: (String) -> Unit): Boolean {
    set(raw)
    return true
}
'''

MEM_RE = re.compile(r'mem\(\s*"([a-zA-Z0-9_]+)"\s*,')
MEMBER_RE = re.compile(
    r"^    (?:(?:override|private|internal|public|lateinit)\s+)*"
    r"(?:var|val)\s+([A-Za-z0-9_]+)\s*:\s*([A-Za-z0-9_<>., ]+?)\s*$",
    re.M,
)
CONST_RE = re.compile(r"^\s*(?:private |internal |public )?const val ([A-Za-z0-9_]+)(?:\s*:\s*[A-Za-z0-9_]+)?\s*=\s*(.+)$", re.M)
NESTED_RE = re.compile(r"^    object ([A-Za-z0-9_]+) \{", re.M)
LITERAL_RE = re.compile(
    r'^(?:-?\d+(?:\.\d+)?[fL]?|true|false|"[^"]*"|0x[0-9A-Fa-f]+\.toInt\(\))$'
)


def default_expr(text, pos):
    """Scans the default argument of a mem call from the comma up to the closing paren."""
    depth, i, in_str = 0, pos, False
    while i < len(text):
        c = text[i]
        if in_str:
            if c == '"' and text[i - 1] != "\\":
                in_str = False
        elif c == '"':
            in_str = True
        elif c in "([{":
            depth += 1
        elif c in ")]}":
            if depth == 0:
                return text[pos:i].strip()
            depth -= 1
        i += 1
    return ""


def const_table(cfg):
    """Every const val of Cfg.kt, both the top level ones and the members of nested objects."""
    table = {}
    for m in CONST_RE.finditer(cfg):
        table[m.group(1)] = m.group(2).strip()
    marks = [(m.start(), m.group(1)) for m in NESTED_RE.finditer(cfg)]
    for idx, (pos, owner) in enumerate(marks):
        end = marks[idx + 1][0] if idx + 1 < len(marks) else len(cfg)
        body = cfg[pos:end]
        for m in CONST_RE.finditer(body):
            table[m.group(1)] = m.group(2).strip()
            table[owner + "." + m.group(1)] = m.group(2).strip()
    return table


def resolve(expr, table):
    """Substitutes const references until only literals are left."""
    for _ in range(6):
        changed = False
        for name in sorted(table, key=len, reverse=True):
            if re.search(r"(?<![A-Za-z0-9_.])" + re.escape(name) + r"(?![A-Za-z0-9_])", expr):
                expr = re.sub(
                    r"(?<![A-Za-z0-9_.])" + re.escape(name) + r"(?![A-Za-z0-9_])",
                    table[name],
                    expr,
                )
                changed = True
        if not changed:
            break
    return expr.strip()


def members(cfg):
    """Splits Cfg.kt into member chunks so a mem call is attributed to its property."""
    marks = [(m.start(), m.group(1), m.group(2)) for m in MEMBER_RE.finditer(cfg)]
    out = []
    for idx, (pos, name, ty) in enumerate(marks):
        end = marks[idx + 1][0] if idx + 1 < len(marks) else len(cfg)
        cut = re.search(
            r"^    (?:(?:override|private|internal|public)\s+)*(?:fun|object|companion|init)\b",
            cfg[pos + 1 : end],
            re.M,
        )
        if cut:
            end = pos + 1 + cut.start()
        out.append((name, ty.strip(), cfg[pos:end]))
    return out


def enum_ids(path, name):
    """Ordered ids of an enum plus its member to id pairs, taken from the declaration."""
    src = io.open(path, encoding="utf-8").read()
    m = re.search(r"enum class " + name + r"\(([^\n]*)\n", src)
    if not m:
        raise SystemExit("enum %s not found in %s" % (name, path))
    # Bound the body at the closing brace of this enum, several enums share one file
    head = src[m.end() :]
    end = re.search(r"^}", head, re.M)
    body = head[: end.start()] if end else head
    # Entries may spread their arguments over several lines, so allow a line break after the paren
    pairs = re.findall(r'^    ([A-Z][A-Z0-9_]*)\(\s*"([a-z0-9_]+)"', body, re.M)
    if not pairs:
        raise SystemExit("no ids parsed for enum %s" % name)
    consts = {}
    for k, i in pairs:
        # Both the member and its id accessor appear as defaults in Cfg.kt
        consts[name + "." + k] = '"%s"' % i
        consts[name + "." + k + ".id"] = '"%s"' % i
    return [i for _, i in pairs], consts


def grouped_keys():
    """Map of every key owned by a settings page plus the page id to title resource map."""
    src = io.open(GROUP_FILE, encoding="utf-8").read()
    page_of, title_of = {}, {}
    for m in re.finditer(
        r'CfgResetGroup\(\s*"([a-z_0-9]+)"\s*,\s*R\.string\.([A-Za-z0-9_]+)\s*,\s*listOf\(([^()]*)\)',
        src,
        re.S,
    ):
        title_of[m.group(1)] = m.group(2)
        for k in re.findall(r'"([a-zA-Z0-9_]+)"', m.group(3)):
            page_of.setdefault(k, m.group(1))
    return page_of, title_of


def title_texts(title_of):
    """Chinese title of every settings page, read from the default string table."""
    src = io.open(STRINGS_FILE, encoding="utf-8").read()
    name = {}
    for m in re.finditer(r'<string name="([A-Za-z0-9_]+)">(.*?)</string>', src, re.S):
        name[m.group(1)] = m.group(2).strip()
    out = {}
    for pid, res in title_of.items():
        out[pid] = name.get(res, pid).replace('"', "'")
    return out


def main():
    cfg = io.open(CFG_FILE, encoding="utf-8").read()
    table = const_table(cfg)
    chunks = members(cfg)

    # key to the property that owns it, plus the default expression of that property
    owner, default = {}, {}
    for name, ty, chunk in chunks:
        for m in MEM_RE.finditer(chunk):
            k = m.group(1)
            if k in owner:
                continue
            owner[k] = (name, ty)
            default[k] = default_expr(chunk, m.end())

    enum_ids_of, enum_const = {}, {}
    for owner_name, path in (("WorkMode", WORK_MODE_FILE), ("AgentMode", AGENT_MODE_FILE)):
        ids, consts = enum_ids(path, owner_name)
        enum_ids_of[owner_name] = ids
        enum_const.update(consts)
    # Enum ids are valid defaults too, so fold them into the const table
    table.update(enum_const)

    page_of, title_of = grouped_keys()
    lines, missing, choices_count = [], [], 0
    for k in sorted(page_of):
        if k not in owner:
            missing.append(k)
            continue
        prop, ty = owner[k]
        if ty == "Boolean":
            kind = "CfgKind.BOOL"
        elif ty == "Int":
            kind = "CfgKind.INT"
        elif ty == "Float":
            kind = "CfgKind.FLOAT"
        elif ty == "String":
            kind = "CfgKind.STRING"
        elif ty in ENUM_TYPES:
            kind = "CfgKind.STRING"
        else:
            raise SystemExit("unsupported type %s for key %s" % (ty, k))
        expr = resolve(default.get(k, ""), table)
        if not LITERAL_RE.match(expr):
            raise SystemExit("default of %s does not resolve to a literal: %r" % (k, expr))
        choices = VALUE_CHOICES.get(k) or (
            enum_ids_of[ty] if ty in ENUM_TYPES else []
        )
        choices_count += 1 if choices else 0
        if ty in ENUM_TYPES:
            read = "{ Cfg.%s.id }" % prop
            write = "{ s -> Cfg.%s = %s.of(s); true }" % (prop, ty)
        elif ty == "String":
            # A String property and a String literal need no conversion, printing one would
            # only add a redundant toString() call to the generated catalog
            read = "{ Cfg.%s }" % prop
            write = "{ s -> cfgSetStr(s) { Cfg.%s = it } }" % prop
        else:
            read = "{ Cfg.%s.toString() }" % prop
            fn = {"Boolean": "cfgSetBool", "Int": "cfgSetInt", "Float": "cfgSetFloat"}.get(
                ty, "cfgSetStr"
            )
            write = "{ s -> %s(s) { Cfg.%s = it } }" % (fn, prop)
        # String backed entries, plain String or enum id, keep the literal as it is
        def_text = expr if kind == "CfgKind.STRING" else "(%s).toString()" % expr
        lines.append(
            '        CfgEntry("%s", "%s", "%s", %s, %s, %s, %s, %s),'
            % (
                k,
                prop,
                page_of[k],
                kind,
                def_text,
                "listOf(" + ", ".join('"%s"' % c for c in choices) + ")",
                read,
                write,
            )
        )
    if missing:
        raise SystemExit("keys without a Cfg property: %s" % ", ".join(missing))

    secret_lines, no_prop = [], []
    for k in SECRET_KEYS:
        if k not in owner:
            no_prop.append(k)
            continue
        prop, ty = owner[k]
        if ty != "String":
            raise SystemExit("secret %s is not a String property" % k)
        secret_lines.append(
            '    CfgSecret("%s", "%s", { v -> runCatching { Cfg.%s = v }.isSuccess }),'
            % (k, prop, prop)
        )
    if no_prop:
        raise SystemExit("secret keys without a Cfg property: %s" % ", ".join(no_prop))

    titles = title_texts(title_of)

    out = [HEADER.rstrip("\n"), BODY.rstrip("\n"), ""]
    out.append("// Settings pages that own editable keys, in the order of the page table")
    out.append("internal val CfgPages: List<Pair<String, String>> =")
    out.append("    listOf(")
    for pid in title_of:
        # A page title may repeat, the id keeps every entry unique
        out.append('        "%s" to "%s",' % (pid, titles[pid]))
    out.append("    )")
    out.append("")
    out.append("// Editable preferences, generated by tools/gen_cfg_catalog.py from Cfg.kt")
    out.append("internal val CfgEntries: List<CfgEntry> by lazy {")
    out.append("    listOf(")
    out.extend(lines)
    out.append("    )")
    out.append("}")
    out.append("")
    out.append("// Direct lookup, the settings tool resolves one key per call")
    out.append("internal val CfgEntryOf: Map<String, CfgEntry> by lazy { CfgEntries.associateBy { it.key } }")
    out.append("")
    out.append("// Write only credentials, generated by tools/gen_cfg_catalog.py")
    out.append("internal val CfgSecrets: List<CfgSecret> =")
    out.append("    listOf(")
    out.extend(secret_lines)
    out.append("    )")
    out.append("")
    out.append("// Direct lookup of one credential by its stored key")
    out.append("internal val CfgSecretOf: Map<String, CfgSecret> = CfgSecrets.associateBy { it.key }")
    out.append("")
    io.open(OUT, "w", encoding="utf-8").write("\n".join(out))

    print(
        "entries=%d choices=%d secrets=%d -> %s"
        % (len(lines), choices_count, len(secret_lines), OUT)
    )


main()