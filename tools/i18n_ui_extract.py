# Inventories hardcoded CJK string literals in the Compose UI layer.
# For every hit it records whether the enclosing function is @Composable, which decides
# between stringResource(R.string.x) and App.self.getString(R.string.x).
# Output is a TAB separated file consumed by tools/i18n_ui_apply.py.
import io
import os
import re
import sys

ROOT = '/storage/emulated/0/AndroidProjects/Baicodex/app/src/main/kotlin/b/ai/ui'
CJK = re.compile(r'[\u4e00-\u9fff]')
LIT = re.compile(r'"((?:[^"\\]|\\.)*)"')
# A function declaration we can use as a scope boundary
FUN_RE = re.compile(r'^(?:private |internal |public |inline |private inline |internal inline )?fun\s')
# Annotations that turn a function into a Composable scope
COMPOSABLE_RE = re.compile(r'^@Composable')
# Files kept out of the i18n scope on purpose
# DevPanel is the developer self test console and stays Chinese by design
EXCLUDE_FILES = {'DevPanel.kt'}
# Diagnostic lines: trace templates, regexes and file paths, never shown as label text
NON_UI_RE = re.compile(r'(shown=|\$|^\\^|\.log|Download/)')
# Settings search keyword table: bilingual by design, matched as free text, so it is
# data rather than UI copy and must not be routed through resources
KEYWORD_RE = re.compile(r'("\s*to\s*"|hintRaw\s*=)')


def locate_scopes(lines):
    """Maps line index -> True when inside a @Composable function."""
    flags = [False] * len(lines)
    inside = False
    for i, line in enumerate(lines):
        s = line.strip()
        if FUN_RE.match(s):
            # Look back up to 6 lines for a @Composable annotation on this function
            inside = False
            for j in range(max(0, i - 6), i):
                if COMPOSABLE_RE.match(lines[j].strip()):
                    inside = True
                    break
        flags[i] = inside
    return flags


def scan(path):
    hits = []
    lines = io.open(path, encoding='utf-8', errors='replace').read().split('\n')
    flags = locate_scopes(lines)
    for idx, line in enumerate(lines):
        s = line.strip()
        if not s or s.startswith(('//', '*', '/*', '*/')):
            continue
        if 'Log.' in s:
            continue
        for m in LIT.finditer(line):
            text = m.group(1)
            if not CJK.search(text):
                continue
            # Instrumentation and log tags are not user facing
            if re.fullmatch(r'[\u4e00-\u9fff]{1,4}', text) and text in ('启动', '配置', '网络'):
                continue
            if NON_UI_RE.search(text):
                continue
            if KEYWORD_RE.search(line):
                continue
            hits.append((idx + 1, 's' if flags[idx] else 'c', text))
            break
    return hits


def main():
    out = sys.argv[1] if len(sys.argv) > 1 else '/storage/emulated/0/AndroidProjects/Baicodex/.docs/tmp/i18n-ui-inventory.tsv'
    rows = []
    for base, _, names in os.walk(ROOT):
        for name in sorted(names):
            if not name.endswith('.kt'):
                continue
            if name in EXCLUDE_FILES:
                continue
            path = os.path.join(base, name)
            rel = path.replace('/storage/emulated/0/AndroidProjects/Baicodex/app/src/main/kotlin/', '')
            for line, mode, text in scan(path):
                rows.append((rel, str(line), mode, text))
    os.makedirs(os.path.dirname(out), exist_ok=True)
    with io.open(out, 'w', encoding='utf-8') as f:
        for r in rows:
            f.write('\t'.join(r) + '\n')
    print('inventory rows:', len(rows), '->', out)
    s = sum(1 for r in rows if r[2] == 's')
    print('composable(s):', s, 'plain(c):', len(rows) - s)


if __name__ == '__main__':
    main()