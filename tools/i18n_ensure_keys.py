# Ensures every key listed in a translation table exists in all five locale files.
# The generic applier skips rows it cannot place safely, so their resources would
# otherwise be missing even though the Kotlin side already references them.
import base64
import io
import os
import sys

RES = '/storage/emulated/0/AndroidProjects/Baicodex/app/src/main/res'
LANGS = ['values', 'values-zh-rTW', 'values-en', 'values-ja', 'values-fr']


def xml_escape(s):
    s = s.replace('&', '&amp;').replace('<', '&lt;').replace('>', '&gt;')
    return s.replace('"', '\\"').replace("'", "\\'")


def main():
    table = sys.argv[1]
    rows = []
    for line in io.open(table, encoding='utf-8'):
        line = line.rstrip('\n')
        if not line.strip() or line.startswith('#'):
            continue
        p = line.split('\t')
        if len(p) != 9:
            continue
        mode, lineno, b64, key, zh, tw, en, ja, fr = p
        rows.append((key, [zh, tw, en, ja, fr]))
    print('table rows:', len(rows))
    for i, lang in enumerate(LANGS):
        path = os.path.join(RES, lang, 'strings.xml')
        s = io.open(path, encoding='utf-8').read()
        add = []
        for key, vals in rows:
            if ('name="%s"' % key) in s:
                continue
            add.append('    <string name="%s">%s</string>' % (key, xml_escape(vals[i])))
        if not add:
            print(lang, 'nothing to add')
            continue
        s = s.replace('</resources>', '\n'.join(add) + '\n</resources>')
        io.open(path, 'w', encoding='utf-8').write(s)
        print(lang, '+%d' % len(add))


if __name__ == '__main__':
    main()