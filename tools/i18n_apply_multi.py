# Applies one multi-file translation table.
# Row format is file, mode, line, base64 literal, key and five translations, grouped
# per file. Keys listed in NON_UI point at log lines and regular expressions, which
# must stay untranslated, so they are skipped before reaching the applier.
import base64
import collections
import io
import os
import subprocess
import sys

PROJ = '/storage/emulated/0/AndroidProjects/Baicodex'
PY = '/data/data/com.termux/files/usr/bin/python3'
TOOLS = os.path.join(PROJ, 'tools')

# Log lines, debug traces and regexes never surface in the UI
NON_UI = {'b4_ime_reported', 'b4_ime_delta', 'b4_missing_fn', 'b4_popup_log_a',
          'b4_diff_regex', 'b4_pet_lines_path'}


def load(path):
    groups = collections.OrderedDict()
    for line in io.open(path, encoding='utf-8'):
        line = line.rstrip('\n')
        if not line.strip() or line.startswith('#'):
            continue
        p = line.split('\t')
        if len(p) != 10:
            print('BAD ROW:', line[:90])
            continue
        rel, mode, lineno, b64, key, zh, tw, en, ja, fr = p
        if key in NON_UI:
            continue
        groups.setdefault(rel, []).append((mode, lineno, b64, key, zh, tw, en, ja, fr))
    return groups


def main():
    table = sys.argv[1]
    groups = load(table)
    tmpdir = os.path.join(PROJ, '.docs/tmp/split')
    os.makedirs(tmpdir, exist_ok=True)
    total = 0
    for rel, rows in groups.items():
        sub = os.path.join(tmpdir, '%s.tsv' % rel.replace('/', '_'))
        io.open(sub, 'w', encoding='utf-8').write(
            '\n'.join('\t'.join(r) for r in rows) + '\n')
        # Ensure the resources exist before the source starts referencing them
        subprocess.run([PY, os.path.join(TOOLS, 'i18n_ensure_keys.py'), sub],
                       cwd=PROJ, check=False, stdout=subprocess.DEVNULL)
        out = subprocess.run([PY, os.path.join(TOOLS, 'i18n_ui_apply.py'), sub,
                              'app/src/main/kotlin/' + rel],
                             cwd=PROJ, capture_output=True, text=True)
        line = [l for l in out.stdout.split('\n') if l.startswith('replaced:')]
        print('%-58s %s' % (rel, line[0] if line else 'no output'))
        if line:
            total += int(line[0].split()[1])
    print('total replaced:', total)


if __name__ == '__main__':
    main()