# Normalizes the bodies and asset names of every release older than v1.9.0.
# Dry run writes the rewritten notes to /data/local/tmp/gh_new_bodies for review.
import io
import json
import os
import re
import subprocess
import sys

SRC = '/data/local/tmp/gh_old_releases.json'
OUT_DIR = '/data/local/tmp/gh_new_bodies'
REPO = 'mubai0122/baicodex'
DOWN = 'https://github.com/' + REPO + '/releases/download/'

# Headings that must be dropped and rebuilt as a single canonical tail block
TAIL_HEADINGS = ('安装包',)


def human_mb(size_bytes: int) -> str:
    # GitHub renders asset sizes as MiB with one decimal
    return '%.1f MB' % (size_bytes / 1048576.0)


def normalize_body(body: str, ver: str, size_bytes: int, date: str) -> str:
    # Rename the asset reference first so the rebuild works on clean text
    body = body.replace('BaiAgent-' + ver + '.apk', 'Baicodex-' + ver + '.apk')
    body = body.replace('baicodexV' + ver, 'Baicodex-' + ver)

    keep = []
    for raw in body.split('\n'):
        line = raw.rstrip()
        stripped = line.lstrip('#').strip()
        # Drop the old install section: heading, package line, update date line
        if stripped in TAIL_HEADINGS:
            continue
        if line.startswith('包：') or line.startswith('包:'):
            continue
        if line.startswith('更新时间'):
            continue
        # Drop the horizontal rule left over from the old install section
        if line.strip() in ('---', '***', '___'):
            continue
        keep.append(line)

    # Normalize every remaining heading to a level three markdown heading
    out = []
    for line in keep:
        if line.startswith('## ') or line.startswith('# '):
            out.append('### ' + line.lstrip('#').strip())
        elif line.startswith('### '):
            out.append(line)
        else:
            out.append(line)

    # Collapse runs of blank lines so the tail block stays flush
    merged = []
    for line in out:
        if line == '' and merged and merged[-1] == '':
            continue
        merged.append(line)
    while merged and merged[-1] == '':
        merged.pop()

    # Append one canonical install block matching the v1.0.1 reference layout
    name = 'Baicodex-' + ver + '.apk'
    url = DOWN + 'v' + ver + '/' + name
    merged.append('')
    merged.append('---')
    merged.append('包：[%s](%s) %s' % (name, url, human_mb(size_bytes)))
    merged.append('更新时间：' + date)
    return '\n'.join(merged) + '\n'


def main() -> int:
    apply = '--apply' in sys.argv
    os.makedirs(OUT_DIR, exist_ok=True)
    releases = json.load(io.open(SRC, encoding='utf-8'))

    for rel in releases:
        tag = rel['tag']
        ver = tag.lstrip('v')
        # Use the single apk asset as the source of truth for size
        apk = next((a for a in rel['assets'] if a['name'].endswith('.apk')), None)
        if apk is None:
            print('SKIP no apk', tag)
            continue
        date = rel['published'][:10]
        new_body = normalize_body(rel['body'], ver, apk['size'], date)
        new_name = 'Baicodex-' + ver + '.apk'

        path = os.path.join(OUT_DIR, tag + '.md')
        with io.open(path, 'w', encoding='utf-8') as f:
            f.write(new_body)
        print('=' * 70)
        print(tag, '| asset:', apk['name'], '->', new_name, '|', human_mb(apk['size']), '|', date)
        print(new_body)

        if not apply:
            continue

        # Rename the asset before touching the body so links stay consistent
        if apk['name'] != new_name:
            subprocess.run(
                ['gh', 'api', '-X', 'PATCH',
                 'repos/%s/releases/assets/%d' % (REPO, apk['id']),
                 '-f', 'name=' + new_name],
                check=True, capture_output=True, text=True)

        # Rewrite the release notes from the generated file
        subprocess.run(['gh', 'release', 'edit', tag, '--notes-file', path],
                       check=True, capture_output=True, text=True)
        print('APPLIED', tag)

    return 0


if __name__ == '__main__':
    raise SystemExit(main())