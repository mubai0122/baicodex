# 代码画图（genimage）

用 `render_media` 工具画一张图。像素由 Rust 内核在设备上直接算，不调模型，所以颜色、位置、字号、换行全都由你写的代码决定。

## 什么时候用

- 要一张**精确可控**的图：海报、卡片、封面、示意图、纯色 / 渐变背景加文字。
- 要图上有**中文**并且排版要指定位置（左 / 中 / 右对齐、限宽换行）。
- 要一次生成**多张**尺寸不同的图。

不要用它去画需要「理解语义」的画面（照片、写实插画），那该用 `generate_image`。

## 最小调用

```json
{"format": "png", "width": 1080, "height": 1440, "script": "media.op({op:'clear', color:'#101820'}); media.op({op:'text', text:'你好', x:0, y:700, size:96, color:'#ffffff', align:'center', maxw:1080});"}
```

同样的东西也能用 ops 数组写，不需要 JS 引擎：

```json
{"format": "png", "ops": [
  {"op": "clear", "color": "#101820"},
  {"op": "rect", "x": 0, "y": 0, "w": 1080, "h": 320, "color": "#1f6feb"},
  {"op": "text", "text": "标题", "x": 64, "y": 120, "size": 88, "color": "#ffffff", "align": "left"}
]}
```

## op 清单

| op | 参数 | 说明 |
|---|---|---|
| `clear` | `color` | 整张铺底 |
| `rect` | `x y w h color` | 实心矩形 |
| `round_rect` | `x y w h r color` | 圆角矩形，`r` 是圆角半径 |
| `circle` | `cx cy r color` | 实心圆 |
| `ring` | `cx cy r w color` | 圆环，`w` 是线宽 |
| `line` | `x1 y1 x2 y2 w color` | 直线 |
| `polygon` | `points color` | 多边形，`points` 至少 3 个 `[x,y]` |
| `gradient_linear` | `angle from to` | 线性渐变，`angle` 是角度（0 = 从左到右，90 = 从上到下） |
| `gradient_radial` | `cx cy r from to` | 径向渐变 |
| `blur` | `r` | 高斯模糊，上限 256 |
| `rotate` | `cx cy angle rad` | 把半径 `rad` 内的区域转 `angle` 度 |
| `text` | `text x y size color align maxw maxlines` | 写字，返回高度与宽度 |
| `frame` | `clear_after` | 记录一帧，`clear_after` 为 true 时记完清屏 |

颜色三种写法都行：`0xff0000ff`（整数）、`"#ff0000"` / `"#ff000080"`（十六进制串）、`[255, 0, 0, 255]`（数组）。

## 排版要点

- `text` 的 `x/y` 是**文字框左上角**，`y` 是首行顶部，不是基线。
- `align` 取 `center` / `right` 时以 `[x, x+maxw]` 这个框为基准，所以居中必须同时给 `maxw`（惯用 `x:0, maxw:W`）。
- 想让一段话自动换行：给 `maxw`（如 `W - 128`）与 `maxlines`，换行按空格与中文逐字断。
- 以 1080 宽为基准：标题 72~120、正文 36~48、脚注 24~30。
- 中文默认已加载系统 CJK 字体（`/system/fonts/NotoSansCJK-Regular.ttc`），画中文不需要额外指定 `font`。

## 成品图套路

```js
// 渐变底 + 高光圆 + 居中标题 + 副标题 + 底部条
const W = 1080, H = 1440
media.op({ op: 'gradient_linear', angle: 90, from: '#0b1b34', to: '#123a63' })
media.op({ op: 'circle', cx: W - 140, cy: 200, r: 260, color: '#1f6feb33' })
media.op({ op: 'text', text: 'Baicodex', x: 0, y: 620, size: 132, color: '#ffffff', align: 'center', maxw: W })
media.op({ op: 'text', text: '让模型自己写代码出图', x: 0, y: 790, size: 44, color: '#9fc4ff', align: 'center', maxw: W })
media.op({ op: 'rect', x: 0, y: H - 96, w: W, h: 96, color: '#0b1b34' })
```

## 注意

- `width` / `height` 上限 4096，默认 720x1280。
- 单帧图用 `format: "png"`；动图与视频走 `genvideo` 技能。
- 返回文本第二行就是产物绝对路径，回复用户时原样带上，聊天里会自动出现图片卡片。
- 内核提示（比如字体没加载）会附在返回文本末尾，别忽略。