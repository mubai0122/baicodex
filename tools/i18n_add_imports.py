# Ensures the given Kotlin files import b.ai.App and b.ai.R.
# The string extractor rewrites literals into App.self.getString calls, but some
# files never imported either symbol, so they need the imports added explicitly.
import io
import os
import sys

ROOT = '/storage/emulated/0/AndroidProjects/Baicodex/app/src/main/kotlin'


def main():
    for rel in sys.argv[1:]:
        path = os.path.join(ROOT, rel)
        lines = io.open(path, encoding='utf-8').read().split('\n')
        have_app = any(l.strip() == 'import b.ai.App' for l in lines)
        have_r = any(l.strip() == 'import b.ai.R' for l in lines)
        if have_app and have_r:
            print('%-58s already ok' % rel)
            continue
        adds = []
        if not have_app:
            adds.append('import b.ai.App')
        if not have_r:
            adds.append('import b.ai.R')
        idx = max((i for i, l in enumerate(lines) if l.startswith('import ')), default=-1)
        lines[idx + 1:idx + 1] = adds
        io.open(path, 'w', encoding='utf-8').write('\n'.join(lines))
        print('%-58s +%d' % (rel, len(adds)))


if __name__ == '__main__':
    main()