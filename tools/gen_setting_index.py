#!/usr/bin/env python3
# 本文件作用：扫描设置页源码，把「每个子页 → 它实际渲染的所有 string 资源」抽成 Kotlin 索引表。
# 背景：设置搜索原来只认手写的 SettingIndex（四十来条），绝大多数设置项根本搜不到。
# 这里按「when(key) 分支 → 分区函数 → 递归跟随其调用的 Composable → 收集 R.string.*」生成全量索引。
# 现在由 Gradle 任务 genSettingIndex 在 preBuild 前自动执行，新增设置项不用再记得手动跑脚本。
# 用法：python3 tools/gen_setting_index.py [项目根目录]
import io, os, re, sys, glob

BASE = sys.argv[1] if len(sys.argv) > 1 else os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ROOT = BASE
SRCS = [ROOT + "/app/src/main/kotlin/b/ai/ui/screen/settings", ROOT + "/app/src/main/kotlin/b/ai/ui/screen/stat"]
SRC = SRCS[0]
OUT = SRC + "/core/SeTextIndex.kt"
SCREEN = SRC + "/core/SettingsScreen.kt"

FUN_RE = re.compile(r"fun\s+(?:[A-Za-z0-9_.]+\.)?([A-Za-z0-9_]+)\s*\(")
RES_RE = re.compile(r"R\.string\.([A-Za-z0-9_]+)")
CALL_RE = re.compile(r"(?<![A-Za-z0-9_.])([A-Za-z0-9_]+)\s*\(")


def body_of(text, start):
    """从函数名后的第一个 { 起做括号配平，返回函数体；找不到返回空串"""
    i = text.find("{", start)
    if i < 0:
        return ""
    depth = 0
    for j in range(i, len(text)):
        c = text[j]
        if c == "{":
            depth += 1
        elif c == "}":
            depth -= 1
            if depth == 0:
                return text[i:j + 1]
    return text[i:]


def collect_funcs():
    """函数名 → 函数体；重名保留最长的那份（跨文件偶有同名小工具）"""
    funcs = {}
    for p in [f for d in SRCS for f in glob.glob(d + "/**/*.kt", recursive=True)]:
        s = io.open(p, encoding="utf-8").read()
        for m in FUN_RE.finditer(s):
            name = m.group(1)
            b = body_of(s, m.end())
            if not b:
                continue
            if name not in funcs or len(b) > len(funcs[name]):
                funcs[name] = b
    return funcs


def page_roots():
    """SettingsScreen 的 when(key) 分支：pageId → 分区函数名"""
    s = io.open(SCREEN, encoding="utf-8").read()
    roots = {}
    for m in re.finditer(r'"([a-z_0-9]+)"\s*->\s*(?:\w+\()?\s*([A-Za-z0-9_]+)\s*\(', s):
        pid, fn = m.group(1), m.group(2)
        if pid in roots:
            continue
        roots[pid] = fn
    return roots


def texts_of(fn, funcs, depth=4):
    """递归跟随调用，收集该分区函数用到的 R.string 名字（保持出现顺序、去重）"""
    seen_f, order = set(), []
    seen_res = set()
    stack = [(fn, 0)]
    while stack:
        name, d = stack.pop()
        if name in seen_f or d > depth:
            continue
        seen_f.add(name)
        body = funcs.get(name, "")
        for m in RES_RE.finditer(body):
            r = m.group(1)
            if r not in seen_res:
                seen_res.add(r)
                order.append(r)
        if d == depth:
            continue
        for m in CALL_RE.finditer(body):
            c = m.group(1)
            if c in funcs and c not in seen_f:
                stack.append((c, d + 1))
    return order


def main():
    funcs = collect_funcs()
    roots = page_roots()
    out = {}
    for pid, fn in roots.items():
        if fn in ("item", "seCatHome", "seChildren", "forEachIndexed", "forEach"):
            continue
        res = texts_of(fn, funcs)
        if res:
            out[pid] = res
    # 父页 ext_hub 没有独立分区函数：它渲染的是子页入口，把子页标题一并算作它的可搜文案
    hub = ["se_hub", "se_hub_mi", "se_hub_music", "se_hub_lan", "se_hub_box"]
    if "ext_hub" not in out:
        out["ext_hub"] = hub
    lines = []
    lines.append("/*")
    lines.append(" * Project:    Baicodex")
    lines.append(" * License:    AGPL-3.0 (GNU Affero General Public License v3.0)")
    lines.append(" *")
    lines.append(" * 本文件由 tools/gen_setting_index.py 生成（Gradle 任务 genSettingIndex 自动触发），请勿手改：")
    lines.append(" * 作用是把「设置子页 → 该页真实渲染的文案」摊平成搜索索引，让搜索不再只认手写的四十来条。")
    lines.append(" */")
    lines.append("")
    lines.append("package b.ai.ui.screen.settings.core")
    lines.append("")
    lines.append("import b.ai.R")
    lines.append("")
    lines.append("/** 子页 id → 该页渲染的文案资源（自动抽取，覆盖页面内所有可见标题与说明） */")
    lines.append("internal val SeTextByPage: Map<String, List<Int>> = mapOf(")
    for pid in sorted(out):
        rs = ", ".join("R.string." + r for r in out[pid])
        lines.append('    "%s" to listOf(%s),' % (pid, rs))
    lines.append(")")
    lines.append("")
    io.open(OUT, "w", encoding="utf-8").write("\n".join(lines))
    print("pages=%d total_res=%d -> %s" % (len(out), sum(len(v) for v in out.values()), OUT))
    for pid in sorted(out):
        print("  %-14s %d" % (pid, len(out[pid])))


main()