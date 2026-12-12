# Collects every GitHub release released before v1.9.0 with body and asset metadata.
# Writes a TSV plus the raw markdown bodies for later rewriting.
import io
import json
import subprocess

OUT_JSON = '/data/local/tmp/gh_old_releases.json'


def main() -> int:
    # Pull all releases through the authenticated gh CLI to dodge rate limits
    raw = subprocess.run(
        ['gh', 'api', 'repos/mubai0122/baicodex/releases?per_page=100'],
        capture_output=True, text=True, check=True).stdout
    releases = json.loads(raw)

    kept = []
    for rel in releases:
        tag = rel['tag_name']
        # Keep only releases strictly older than v1.9.0
        if is_before_190(tag):
            kept.append({
                'tag': tag,
                'name': rel.get('name'),
                'published': rel.get('published_at'),
                'body': rel.get('body') or '',
                'assets': [{
                    'id': a['id'],
                    'name': a['name'],
                    'size': a['size'],
                    'downloads': a['download_count'],
                } for a in rel.get('assets', [])],
            })

    with io.open(OUT_JSON, 'w', encoding='utf-8') as f:
        json.dump(kept, f, ensure_ascii=False, indent=1)

    print('collected', len(kept), 'releases ->', OUT_JSON)
    for item in kept:
        names = ','.join(a['name'] for a in item['assets'])
        print(item['tag'], '|', names)
    return 0


def is_before_190(tag: str) -> bool:
    # Compare the numeric prefix against 1.9.0
    core = tag.lstrip('v').split('-')[0]
    parts = []
    for piece in core.split('.'):
        if piece.isdigit():
            parts.append(int(piece))
        else:
            break
    while len(parts) < 3:
        parts.append(0)
    return tuple(parts[:3]) < (1, 9, 0)


if __name__ == '__main__':
    raise SystemExit(main())