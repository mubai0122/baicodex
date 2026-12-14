#!/usr/bin/env python3
"""Push a set of local files to a GitHub branch through the Data API.

Why this exists: the Data API defaults the commit identity to the account profile
name, which leaked several different author names into the repository history.
Every commit created here is explicitly authored and committed as AUTHOR below.

Usage:
    python3 tools/gh_push.py --msg "docs: update readme" README.md docs/show/a.png
    python3 tools/gh_push.py --msg "..." --delete docs/show/old.png
    python3 tools/gh_push.py --msg "..." --dry-run README.md

The tree is built on top of the current remote head, so local dirty worktree
changes that are not listed on the command line never reach the remote.
"""

import argparse
import base64
import json
import os
import sys
import time
import urllib.error
import urllib.request

ROOT = '/storage/emulated/0/AndroidProjects/Baicodex'
REPO = 'mubai0122/baicodex'
BRANCH = 'main'
TOKEN_FILE = os.path.join(ROOT, '.config/.ghtoken')

# Hard rule, see .docs/focus.md. Never rely on the API default identity here.
AUTHOR = {
    'name': 'mubai0122',
    'email': '233700642+mubai0122@users.noreply.github.com',
}

# Network on mobile is flaky, retry transient failures only
RETRY_TRIES = 4
RETRY_DELAY = 4


def call(url, data=None, method='GET', timeout=120):
    """Send one authenticated JSON request and return the decoded response."""
    body = json.dumps(data).encode() if data is not None else None
    req = urllib.request.Request(url, data=body, method=method)
    req.add_header('Authorization', 'Bearer ' + _token())
    req.add_header('Accept', 'application/vnd.github+json')
    req.add_header('User-Agent', 'bai-gh-push')
    if body is not None:
        req.add_header('Content-Type', 'application/json')
    try:
        with urllib.request.urlopen(req, timeout=timeout) as resp:
            text = resp.read().decode()
    except urllib.error.HTTPError as e:
        detail = e.read().decode()[:500]
        raise SystemExit('HTTP %d on %s %s\n%s' % (e.code, method, url, detail))
    return json.loads(text) if text.strip() else {}


_TOKEN_CACHE = {}


def _token():
    """Read the token once and keep it in memory for the rest of the run."""
    if 'v' not in _TOKEN_CACHE:
        with open(TOKEN_FILE) as f:
            _TOKEN_CACHE['v'] = f.read().strip()
    return _TOKEN_CACHE['v']


def retry(fn):
    """Run fn with small exponential backoff, re-raise on the last attempt."""
    for i in range(1, RETRY_TRIES + 1):
        try:
            return fn()
        except SystemExit:
            raise
        except Exception as e:
            if i == RETRY_TRIES:
                raise
            print('  retry %d/%d after %s' % (i, RETRY_TRIES, e))
            time.sleep(RETRY_DELAY * i)


def blob_for(rel):
    """Upload one worktree file as a blob and return its sha."""
    path = os.path.join(ROOT, rel)
    with open(path, 'rb') as f:
        data = f.read()
    blob = retry(lambda: call('https://api.github.com/repos/%s/git/blobs' % REPO, data={
        'content': base64.b64encode(data).decode('ascii'),
        'encoding': 'base64',
    }, method='POST', timeout=300))
    print('blob', rel, blob['sha'][:10], len(data), 'bytes')
    return blob['sha']


def main():
    ap = argparse.ArgumentParser(description='Push files to GitHub with a fixed commit identity')
    ap.add_argument('--msg', required=True, help='commit message')
    ap.add_argument('--delete', action='append', default=[], help='remote path to delete')
    ap.add_argument('--dry-run', action='store_true', help='stop before creating the commit')
    ap.add_argument('paths', nargs='*', help='worktree relative paths to upload')
    args = ap.parse_args()

    if not args.paths and not args.delete:
        raise SystemExit('nothing to push')

    head = call('https://api.github.com/repos/%s/git/ref/heads/%s' % (REPO, BRANCH))
    parent = head['object']['sha']
    base_tree = call('https://api.github.com/repos/%s/git/commits/%s' % (REPO, parent))['tree']['sha']
    print('parent', parent, 'base tree', base_tree)

    entries = []
    for rel in args.paths:
        entries.append({'path': rel, 'mode': '100644', 'type': 'blob', 'sha': blob_for(rel)})
    # A null sha in a tree entry means "remove this path"
    for rel in args.delete:
        entries.append({'path': rel, 'mode': '100644', 'type': 'blob', 'sha': None})
        print('delete', rel)

    tree = retry(lambda: call('https://api.github.com/repos/%s/git/trees' % REPO, data={
        'base_tree': base_tree,
        'tree': entries,
    }, method='POST', timeout=300))
    print('tree', tree['sha'])

    if args.dry_run:
        print('dry run, stop before commit')
        return

    payload = {
        'message': args.msg,
        'tree': tree['sha'],
        'parents': [parent],
        'author': AUTHOR,
        'committer': AUTHOR,
    }
    commit = retry(lambda: call('https://api.github.com/repos/%s/git/commits' % REPO,
                                data=payload, method='POST', timeout=300))
    print('commit', commit['sha'])

    version = commit.get('verification', {})
    print('verified', version.get('verified'), version.get('reason'))

    ref = retry(lambda: call('https://api.github.com/repos/%s/git/refs/heads/%s' % (REPO, BRANCH),
                             data={'sha': commit['sha'], 'force': False},
                             method='PATCH', timeout=300))
    print('ref updated ->', ref['object']['sha'])


if __name__ == '__main__':
    sys.exit(main())
