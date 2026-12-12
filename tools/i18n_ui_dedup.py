# Checks how many hardcoded UI literals already exist as a Chinese value in values/strings.xml.
# Matched literals can reuse the existing key and get all four translations for free,
# which shrinks the real translation backlog and keeps terminology consistent.
import collections
import io
import os
import xml.etree.ElementTree as ET

PROJ = '/storage/emulated/0/AndroidProjects/Baicodex'
RES = os.path.join(PROJ, 'app/src/main/res')
INV = os.path.join(PROJ, '.docs/tmp/i18n-ui-inventory.tsv')
LANGS = ['values', 'values-zh-rTW', 'values-en', 'values-ja', 'values-fr']


def load(directory):
    entries = {}
    for name in sorted(os.listdir(directory)):
        if not (name.startswith('strings') and name.endswith('.xml')):
            continue
        tree = ET.parse(os.path.join(directory, name))
        for el in tree.getroot().findall('string'):
            key = el.attrib.get('name')
            if key:
                entries[key] = el.text or ''
    return entries


def main():
    base = load(os.path.join(RES, 'values'))
    rev = collections.defaultdict(list)
    for k, v in base.items():
        rev[v.strip()].append(k)

    others = {l: load(os.path.join(RES, l)) for l in LANGS[1:]}

    rows = [l.rstrip('\n').split('\t') for l in io.open(INV, encoding='utf-8') if l.strip()]
    hit = 0
    full = 0
    miss = collections.Counter()
    for rel, line, mode, text in rows:
        key_candidates = rev.get(text.strip())
        if not key_candidates:
            miss[rel] += 1
            continue
        hit += 1
        # Prefer a key that already has all four translations
        if any(all(others[l].get(k) for l in LANGS[1:]) for k in key_candidates):
            full += 1
    print('inventory rows      :', len(rows))
    print('already have a key  :', hit)
    print('  with full 4 locales:', full)
    print('need fresh translation:', len(rows) - hit)
    print('--- top files still needing translation ---')
    for k, v in miss.most_common(12):
        print('%4d %s' % (v, k))


if __name__ == '__main__':
    main()