# Removes duplicate <string> entries, keeping the first occurrence per key.
# Both the table applier and the ensure-keys helper can insert the same resource,
# and AAPT2 refuses to build once a key appears twice in one file.
import collections
import io
import os
import re
import sys

RES = '/storage/emulated/0/AndroidProjects/Baicodex/app/src/main/res'
LANGS = ['values', 'values-zh-rTW', 'values-en', 'values-ja', 'values-fr']
ROW = re.compile(r'^\s*<string\s+name="([^"]+)"')


def main():
    total = 0
    for lang in LANGS:
        path = os.path.join(RES, lang, 'strings.xml')
        lines = io.open(path, encoding='utf-8').read().split('\n')
        seen = set()
        out = []
        dropped = collections.Counter()
        for line in lines:
            m = ROW.match(line)
            if m:
                key = m.group(1)
                if key in seen:
                    dropped[key] += 1
                    continue
                seen.add(key)
            out.append(line)
        if dropped:
            io.open(path, 'w', encoding='utf-8').write('\n'.join(out))
            total += sum(dropped.values())
            print(lang, 'removed', sum(dropped.values()), dict(dropped))
    print('total removed:', total)


if __name__ == '__main__':
    main()