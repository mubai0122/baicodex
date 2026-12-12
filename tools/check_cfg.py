#!/usr/bin/env python3
# 本文件作用：静态体检 Cfg.kt 的属性声明，抓两类「设置会静默失效」的问题：
# 1) 同一个属性块里前三个 mem("key") 不一致（getter 写一个 key、setter 写另一个，改完不生效/不落盘）
# 2) 两个属性复用同一个 key（互相覆盖）
# 回读已由 Cfg.loadAll 全自动完成，这里只查声明本身。退出码 0=无问题，1=有问题。
import io, re, sys, os

BASE = sys.argv[1] if len(sys.argv) > 1 else os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
P = os.path.join(BASE, 'app/src/main/kotlin/b/ai/core/cfg/app/Cfg.kt')
src = io.open(P, encoding='utf-8').read().split('\n')

prop_re = re.compile(r'^    var (\w+):')
key_re = re.compile(r'mem\("([a-z0-9_]+)"')

blocks = []  # (name, start_line, [keys])
cur = None
for i, line in enumerate(src):
    m = prop_re.match(line)
    if m:
        if cur:
            blocks.append(cur)
        cur = (m.group(1), i + 1, [])
        continue
    if cur and line and not line.startswith('    '):
        blocks.append(cur)
        cur = None
        continue
    if cur:
        cur[2].extend(key_re.findall(line))
if cur:
    blocks.append(cur)

bad_key, owners = [], {}
for name, ln, keys in blocks:
    uniq = list(dict.fromkeys(keys))
    if len(uniq) > 1:
        bad_key.append((name, ln, uniq))
    for k in uniq:
        owners.setdefault(k, []).append((name, ln))

dup = {k: v for k, v in owners.items() if len({n for n, _ in v}) > 1}

print('属性块 =', len(blocks), '| 不同 key =', len(owners))
print('key 不一致 =', len(bad_key))
for name, ln, uniq in bad_key:
    print('  L%-5d %s -> %s' % (ln, name, ', '.join(uniq)))
print('key 被多个属性复用 =', len(dup))
for k, v in sorted(dup.items()):
    print('  %-22s %s' % (k, ', '.join('%s(L%d)' % (n, l) for n, l in v)))
sys.exit(1 if (bad_key or dup) else 0)
