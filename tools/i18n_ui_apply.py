# Applies one translation table to one Kotlin file and writes all five locales.
# Table format, TAB separated, no header:
#   mode  line  literal_base64  key  zh  zhTW  en  ja  fr
# mode s -> stringResource(R.string.key), mode c -> App.self.getString(R.string.key)
# The literal is base64 encoded so that tabs, quotes and newlines survive the trip.
# A row is skipped with a MANUAL marker when the literal sits inside a concatenation,
# because such a fragment must be merged into a format string by hand instead.
import base64
import io
import os
import re
import sys

PROJ = '/storage/emulated/0/AndroidProjects/Baicodex'
RES = os.path.join(PROJ, 'app/src/main/res')
LANGS = ['values', 'values-zh-rTW', 'values-en', 'values-ja', 'values-fr']
# Placeholder characters that must be escaped inside Android string resources
ESCAPES = [('&', '&amp;')]


def xml_escape(s):
    s = s.replace('&', '&amp;').replace('<', '&lt;').replace('>', '&gt;')
    s = s.replace('"', '\\"').replace("'", "\\'")
    return s


def load_table(path):
    rows = []
    for line in io.open(path, encoding='utf-8'):
        line = line.rstrip('\n')
        if not line.strip() or line.startswith('#'):
            continue
        p = line.split('\t')
        if len(p) != 9:
            print('BAD ROW (expect 9 cols):', line[:80])
            continue
        mode, lineno, lit_b64, key, zh, tw, en, ja, fr = p
        rows.append({
            'mode': mode,
            'line': int(lineno),
            'lit': base64.b64decode(lit_b64).decode('utf-8'),
            'key': key,
            'vals': [zh, tw, en, ja, fr],
        })
    return rows


def is_safe_site(lines, idx, lit):
    """True when the literal stands alone, not glued to a concatenation or template."""
    line = lines[idx]
    # Find the literal occurrence
    pos = line.find('"' + lit + '"')
    if pos < 0:
        return False
    before = line[:pos].rstrip()
    after = line[pos + len(lit) + 2:].lstrip()
    # A '+' right before means this is the tail of a concatenation
    if before.endswith('+'):
        return False
    # A '+' right after means this is the head of a concatenation
    if after.startswith('+'):
        return False
    return True


def write_locale(key, vals, report):
    for i, lang in enumerate(LANGS):
        path = os.path.join(RES, lang, 'strings.xml')
        s = io.open(path, encoding='utf-8').read()
        if ('name="%s"' % key) in s:
            continue
        entry = '    <string name="%s">%s</string>' % (key, xml_escape(vals[i]))
        s = s.replace('</resources>', entry + '\n</resources>')
        io.open(path, 'w', encoding='utf-8').write(s)
        report[lang] = report.get(lang, 0) + 1


def main():
    table_path, target = sys.argv[1], sys.argv[2]
    rows = load_table(table_path)
    full = os.path.join(PROJ, target)
    lines = io.open(full, encoding='utf-8').read().split('\n')

    done = skipped = 0
    report = {}
    for row in rows:
        idx = row['line'] - 1
        # Line numbers may drift if an earlier edit removed a line, so re-locate by literal
        if idx < 0 or idx >= len(lines) or ('"' + row['lit'] + '"') not in lines[idx]:
            found = -1
            for j, l in enumerate(lines):
                if ('"' + row['lit'] + '"') in l:
                    found = j
                    break
            if found < 0:
                print('MISS', row['key'], row['lit'][:30])
                skipped += 1
                continue
            idx = found
        if not is_safe_site(lines, idx, row['lit']):
            print('MANUAL', row['key'], row['lit'][:40].replace('\n', ' '))
            skipped += 1
            continue
        call = ('stringResource(R.string.%s)' if row['mode'] == 's'
                else 'App.self.getString(R.string.%s)') % row['key']
        lines[idx] = lines[idx].replace('"' + row['lit'] + '"', call, 1)
        write_locale(row['key'], row['vals'], report)
        done += 1

    io.open(full, 'w', encoding='utf-8').write('\n'.join(lines))
    print('replaced:', done, 'skipped:', skipped)
    print('xml added per locale:', report)


if __name__ == '__main__':
    main()