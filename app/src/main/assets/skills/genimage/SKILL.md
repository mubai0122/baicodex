---
name: genimage
description: 用 render_media 现场画一张图：渐变底、圆角卡片、文字排版都由代码精确控制，产物落到磁盘可直接预览 / 发送。要精确可控的门面图、海报、卡片、示意图时使用。
---

# 代码画图（genimage）

这份说明给不带 BaiAgent DSL 的运行时读，等价做法是调用 `render_media` 并给 `format: "png"`。

## 何时用

- 图上的每个像素都要自己定：海报、封面、卡片、示意图。
- 要中文并按指定位置排版。

需要「理解语义」的画面（照片、写实插画）用 `generate_image`，不要用这里。

## 调用形状

```json
{
  "format": "png",
  "width": 1080,
  "height": 1440,
  "ops": [
    {"op": "gradient_linear", "angle": 90, "from": "#0b1b34", "to": "#123a63"},
    {"op": "text", "text": "标题", "x": 0, "y": 620, "size": 132, "color": "#ffffff", "align": "center", "maxw": 1080}
  ]
}
```

也可以把 `ops` 换成 `script`（一段 JS，用 `media.op({...})` 逐条画）。op 清单与排版细节见本目录 `README.md`。

## 关键约束

- 颜色支持 `0xff0000ff` / `"#ff0000"` / `[255,0,0,255]` 三种写法。
- `text` 要居中必须同时给 `maxw` 与 `align`。
- 返回文本第二行是产物绝对路径，回复时原样带上才会出卡片。