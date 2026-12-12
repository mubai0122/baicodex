# Normalises a batch of freshly extracted strings to App.self.getString.
# The extractor cannot always tell whether a literal sits inside a Composable
# lambda (LazyListScope item{}, click handlers, remember initialisers), and a
# wrong guess is a compile error. App.self.getString compiles in every scope and
# still follows the locale because a language change recreates the activity.
import io
import os
import re
import sys

ROOT = '/storage/emulated/0/AndroidProjects/Baicodex/app/src/main/kotlin'


def ensure_imports(src):
    # Insert both imports after the last existing import line, so files that never
    # referenced resources before still get them without a dedicated header rule.
    lines = src.split('\n')
    have_app = any(l.strip() == 'import b.ai.App' for l in lines)
    have_r = any(l.strip() == 'import b.ai.R' for l in lines)
    if have_app and have_r:
        return src
    out = []
    inserted = False
    for line in lines:
        out.append(line)
        if not inserted and line.startswith('import '):
            # Delay until the last import to keep the block contiguous
            continue
    idx = max([i for i, l in enumerate(lines) if l.startswith('import ')], default=-1)
    adds = []
    if not have_app:
        adds.append('import b.ai.App')
    if not have_r:
        adds.append('import b.ai.R')
    lines[idx + 1:idx + 1] = adds
    return '\n'.join(lines)


def main():
    prefix = sys.argv[1]
    files = sys.argv[2:]
    total = 0
    for rel in files:
        path = os.path.join(ROOT, rel)
        src = io.open(path, encoding='utf-8').read()
        before = src.count('stringResource(R.string.%s' % prefix)
        src = src.replace('stringResource(R.string.%s' % prefix, 'App.self.getString(R.string.%s' % prefix)
        src = ensure_imports(src)
        io.open(path, 'w', encoding='utf-8').write(src)
        print('%s  converted %d' % (rel, before))
        total += before
    print('total:', total)


if __name__ == '__main__':
    main()