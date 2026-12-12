# Scans Kotlin sources for hardcoded Chinese UI literals that never went through R.string.
# Prints per-file counts so the i18n backlog can be triaged before rewriting anything.
import io
import os
import re

ROOT = '/storage/emulated/0/AndroidProjects/Baicodex/app/src/main/kotlin'
CJK = re.compile(r'[\u4e00-\u9fff]')
# Skip lines that are obvious comments, KDoc, or log messages
SKIP_PREFIX = ('//', '*', '/*', '*/')


def scan_file(path: str) -> list:
    hits = []
    with io.open(path, encoding='utf-8', errors='replace') as f:
        for no, line in enumerate(f, 1):
            s = line.strip()
            if not s or s.startswith(SKIP_PREFIX):
                continue
            if 'Log.' in s or '//' in s[:s.find('"') if '"' in s else len(s)]:
                # Drop pure comment tails and logging calls
                if 'Log.' in s:
                    continue
            if not CJK.search(s):
                continue
            # Keep only lines that hold a string literal containing CJK
            for m in re.finditer(r'"([^"\\]*(?:\\.[^"\\]*)*)"', s):
                text = m.group(1)
                if CJK.search(text):
                    hits.append((no, s))
                    break
    return hits


def main() -> int:
    total = 0
    per_file = []
    for base, _, names in os.walk(ROOT):
        for name in names:
            if not name.endswith('.kt'):
                continue
            path = os.path.join(base, name)
            hits = scan_file(path)
            if hits:
                rel = path.replace(ROOT + '/', '')
                per_file.append((len(hits), rel, hits))
                total += len(hits)
    per_file.sort(reverse=True)
    print('total hardcoded CJK literal lines:', total)
    for n, rel, hits in per_file:
        print('%4d  %s' % (n, rel))
    return 0


if __name__ == '__main__':
    raise SystemExit(main())