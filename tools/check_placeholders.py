# Checks placeholder consistency between the base values/strings.xml and every locale.
# Reports keys whose %n$s/%n$d argument indexes differ from the base resource.

import re
import sys


def load(path):
    text = open(path, encoding='utf-8').read()
    out = {}
    for match in re.finditer(
        r'<(string|plurals)\b([^>]*)name="([a-zA-Z0-9_]+)"([^>]*)>(.*?)</\1>',
        text,
        re.S,
    ):
        # Strings marked formatted="false" use Kotlin string templates instead of positional args
        if 'formatted="false"' in match.group(0):
            continue
        out[match.group(3)] = match.group(5)
    return out


def placeholders(value):
    return sorted(set(re.findall(r'%(\d+)\$[sd]', value)))



base = load('values/strings.xml')
total = 0
for locale in [
    'values-en/strings.xml',
    'values-fr/strings.xml',
    'values-ja/strings.xml',
    'values-zh-rTW/strings.xml',
    'values-ru/strings.xml',
]:
    target = load(locale)
    bad = []
    for key, value in target.items():
        if key in base:
            expected = placeholders(base[key])
            actual = placeholders(value)
            if expected != actual:
                bad.append((key, expected, actual))
    total += len(bad)
    print(locale, 'placeholder-mismatch:', len(bad))
    for item in bad[:10]:
        print('   ', item)

print('total mismatches:', total)
sys.exit(0)
