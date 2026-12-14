#!/usr/bin/env python3
# Copyright (c) 2024-2026 Baicodex contributors
# SPDX-License-Identifier: AGPL-3.0-or-later
#
# Regenerates docs/contrib-i18n.md, the single reference file translators need:
# every string key from app/src/main/res/values with its base (usually Chinese)
# text and every plural. System prompts are intentionally excluded: they are
# in-house copy maintained outside the translation workflow. Run it after
# touching any of those sources:
#
#   python3 tools/gen_i18n_doc.py
#
# The generated markdown must never be edited by hand.

import re
from pathlib import Path

# Resolve the repo root from this script location, so the tool works from any cwd.
ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "app/src/main/res"
# Source strings always live in the default values folder, everything else is a translation.
BASE = RES / "values"
OUT = ROOT / "docs/contrib-i18n.md"

STRING_RE = re.compile(r'<string\b([^>]*)>(.*?)</string>', re.S)
PLURAL_RE = re.compile(r'<plurals\b([^>]*)>(.*?)</plurals>', re.S)
ITEM_RE = re.compile(r'<item\b([^>]*)>(.*?)</item>', re.S)

# Any CJK character marks a row whose source text really is Chinese.
CJK_RE = re.compile(r"[\u4e00-\u9fff]")

# Format placeholders that must survive translation verbatim.
PH_RE = re.compile(r"%(\d+\$)?[sdfx]|\{[a-zA-Z_][a-zA-Z0-9_]*\}|%[1-9]\$[sdf]")

LANG_DIRS = [
    ("values-en", "English"),
    ("values-ja", "日本語"),
    ("values-fr", "Français"),
    ("values-zh-rTW", "繁體中文"),
    ("values-ru", "Русский"),
]


def discover_files():
    """All default values xml files that actually carry strings, main file first."""
    names = [p.name for p in sorted(BASE.glob("*.xml")) if p.name != "strings.xml"]
    return ["strings.xml"] + names


def unescape(text: str) -> str:
    """Keep the raw XML body but turn literal newlines into visible markers."""
    return text.replace("\r\n", " ").replace("\n", " ").strip()


def attr(attrs: str, key: str) -> str:
    m = re.search(key + r'="([^"]*)"', attrs)
    return m.group(1) if m else ""


def parse_file(path: Path):
    """Return (strings, plurals) as ordered lists of tuples."""
    if not path.is_file():
        return [], []
    src = path.read_text(encoding="utf-8")
    # Drop comments so commented out entries never reach the doc.
    src = re.sub(r"<!--.*?-->", "", src, flags=re.S)
    strings = []
    for attrs, body in STRING_RE.findall(src):
        name = attr(attrs, "name")
        if not name:
            continue
        no_translate = attr(attrs, "translatable") == "false"
        # formatted="false" means the body carries no real placeholders to check.
        no_format = attr(attrs, "formatted") == "false"
        strings.append((name, unescape(body), no_translate, no_format))
    plurals = []
    for attrs, body in PLURAL_RE.findall(src):
        name = attr(attrs, "name")
        if not name:
            continue
        items = [(attr(a, "quantity"), unescape(b)) for a, b in ITEM_RE.findall(body)]
        plurals.append((name, items))
    return strings, plurals


def cell(text: str) -> str:
    """Escape a table cell: pipes break the row, backticks confuse emphasis."""
    return text.replace("|", "\\|").replace("`", "'")


def placeholders(text: str, no_format: bool = False) -> str:
    # formatted="false" bodies are literal text, a percent inside is not a placeholder.
    if no_format:
        return ""
    found = []
    for m in PH_RE.finditer(text):
        if m.group(0) not in found:
            found.append(m.group(0))
    return ", ".join("`" + p + "`" for p in found) if found else ""


def lang_coverage():
    """Count how many keys each language folder ships, for the progress table."""
    rows = []
    # Baseline first, so the reader can compute the gap at a glance.
    base_keys = 0
    for name in discover_files():
        strings, _ = parse_file(BASE / name)
        base_keys += len(strings)
    rows.append(("values", "默认（基准）", base_keys))
    for folder, label in LANG_DIRS:
        d = RES / folder
        keys = 0
        if d.is_dir():
            for f in d.glob("*.xml"):
                src = re.sub(r"<!--.*?-->", "", f.read_text(encoding="utf-8"), flags=re.S)
                keys += len(STRING_RE.findall(src))
        rows.append((folder, label, keys))
    return rows


def main() -> None:
    lines = []
    add = lines.append

    add("# 多语言键值对照表")
    add("")
    add("贡献者翻译用。这里是全部 Android 字符串资源的**基准原文**（绝大多数为中文），")
    add("在对应语言的 `values-<语言>/strings.xml` 里按下表逐个补上译文即可。")
    add("")
    add("系统提示词属于项目自有文案，不参与翻译流程，因此不在本表内。")
    add("")
    add("本文件由 `tools/gen_i18n_doc.py` 从 `app/src/main/res/values/*.xml` 生成，")
    add("改动源码后在仓库根目录跑")
    add("`python3 tools/gen_i18n_doc.py` 重新生成，不要手工编辑表格内容。")
    add("")
    add("## 目录结构")
    add("")
    add("| 目录 | 语言 | 说明 |")
    add("| --- | --- | --- |")
    add("| `values` | 默认（中文） | 基准文件，新增 key 一律先写这里 |")
    add("| `values-en` | English | 单文件 `strings.xml` |")
    add("| `values-ja` | 日本語 | 单文件 `strings.xml` |")
    add("| `values-fr` | Français | 按模块拆成 15 个 xml |")
    add("| `values-zh-rTW` | 繁體中文 | 单文件 `strings.xml` |")
    add("| `values-ru` | Русский | 单文件 `strings.xml`，已全量覆盖 |")
    add("")
    add("## 翻译须知")
    add("")
    add("1. 只改译文，不要改 `name` 属性、不要新增或删除 key。")
    add("2. 占位符必须原样保留：`%1$s`、`%d`、`%1$d` 之类一个都不能少，也不能改序号。")
    add("   表格最后一列列出了该条用到的占位符，可作为自检清单。")
    add("3. 英文里的撇号必须转义成 `\\'`，否则 AAPT2 编译失败。")
    add("4. 换行写成 `\\n`（字面反斜杠 + n），不要真的换行。")
    add("5. 每条译文都要写在一行里；长文本也不要折行。")
    add("6. `<string>` 里的 `<b>` / `<i>` 等标签要保留，位置可随语序调整。")
    add("7. 标了 `translatable=\"false\"` 的条目不要翻译，它们会被原样沿用。")
    add("8. 部分 key 的基准值本身不含中文（例如 `new_ui_*` 系列，值就是英文原文，")
    add("   另有少量是 `%1$d dp`、`、` 之类的纯符号片段），表格里会额外标注")
    add("   `（基准无中文）`。这类条目各家译文照原文意思翻译即可，没有中文可参照。")
    add("9. 标注 `formatted=\"false\"` 的条目正文按字面处理，表格里不列占位符。")
    add("10. 提交前在 `app/src/main/res` 下跑一次 `python3 ../../tools/check_placeholders.py`，")
    add("    输出 `total mismatches: 0` 才算通过。")
    add("")
    add("## 各语言当前进度")
    add("")
    add("只统计 `<string>` 条目数量，不含 `<plurals>`；与基准总量对比即可看出缺口。")
    add("")
    add("| 目录 | 语言 | 条数 |")
    add("| --- | --- | --- |")
    for folder, label, keys in lang_coverage():
        add("| `" + folder + "` | " + label + " | " + str(keys) + " |")
    add("")

    total_strings = 0
    total_plurals = 0
    total_plural_items = 0
    for name in discover_files():
        strings, plurals = parse_file(BASE / name)
        total_strings += len(strings)
        total_plurals += len(plurals)
        total_plural_items += sum(len(items) for _, items in plurals)
        if not strings and not plurals:
            continue
        add("## " + name)
        add("")
        if strings:
            add("### 字符串")
            add("")
            add("| key | 基准原文 | 占位符 |")
            add("| --- | --- | --- |")
            for key, text, no_translate, no_format in strings:
                flag = "" if not no_translate else "（不翻译）"
                # A source row with no CJK character has no Chinese text to translate from.
                if not CJK_RE.search(text):
                    flag += "（基准无中文）"
                add("| `" + key + "` | " + cell(text) + flag + " | " + placeholders(text, no_format) + " |")
            add("")
        if plurals:
            add("### 复数")
            add("")
            add("| key | quantity | 基准原文 |")
            add("| --- | --- | --- |")
            for key, items in plurals:
                for q, text in items:
                    add("| `" + key + "` | `" + q + "` | " + cell(text) + " |")
            add("")

    add("## 统计")
    add("")
    add("- 字符串条目：`" + str(total_strings) + "`")
    add("- 复数条目：`" + str(total_plurals) + "` 个 key，展开共 `" + str(total_plural_items) + "` 行")
    add("")

    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.write_text("\n".join(lines), encoding="utf-8")
    print("wrote", OUT, "strings", total_strings, "plurals", total_plurals, "prompt", len(prompt))


main()