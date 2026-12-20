# 代码做动画（genvideo）

用 `render_media` 一帧一帧画出来，再导出成 `gif` 或 `mp4`。mp4 走系统 MediaCodec，产物可在聊天里直接播放、发送、转发。

## 什么时候用

- 要做**程序化动画**：加载条、数据条生长、粒子、滚动文字、几何变换。
- 要**精确时长与帧率**的短片（比如 3 秒 24fps 的循环动图）。
- 要 mp4 且需要**带音轨**：视频与音轨在一次调用里生成，内核会自动混流。

需要写实运镜 / 真实画面，用 `generate_video`（调模型）；这里只管代码能算出来的画面。

## 两种格式怎么选

| 格式 | 特点 | 适用 |
|---|---|---|
| `gif` | 纯 Rust 编码，无需硬件，文件小、颜色 256 色 | 短循环、表情包、示意图动图 |
| `mp4` | 走 MediaCodec（H.264），支持音轨，体积小画质好 | 需要发出去、要声音、时长稍长 |

## 核心机制：frame

每画完一帧就调一次 `media.op({op:'frame'})`，内核把当前画布快照存进帧列表：

```js
for (let i = 0; i < 36; i++) {
  media.op({ op: 'clear', color: '#0b1b34' })
  media.op({ op: 'circle', cx: 60 + i * 28, cy: 360, r: 46, color: '#1f6feb' })
  media.op({ op: 'frame' })
}
```

- `frame` 的 `clear_after: true` 表示记完自动清屏，省掉手动 clear。
- 帧数上限 **600**，超出会被丢弃并在提示里说明。600 帧 @ 24fps 正好 25 秒。

## 最小调用（gif）

```json
{
  "format": "gif",
  "width": 720,
  "height": 720,
  "fps": 24,
  "script": "for (let i=0;i<48;i++){ media.op({op:'clear',color:'#0b1b34'}); media.op({op:'circle',cx:360,cy:360,r:60+i*2,color:'#1f6feb88'}); media.op({op:'frame'}); }"
}
```

## 最小调用（mp4 带音轨）

```json
{
  "format": "mp4",
  "width": 720,
  "height": 1280,
  "fps": 24,
  "script": "media.op({op:'audio',rate:44100,seconds:2}); media.op({op:'tone',start:0,dur:0.4,hz:'A4',wave:'sine',gain:0.5}); media.op({op:'tone',start:0.5,dur:0.4,hz:'C#5',wave:'triangle',gain:0.45}); media.op({op:'master',peak:0.95}); for(let i=0;i<48;i++){ media.op({op:'clear',color:'#0b1b34'}); media.op({op:'text',text:'♪',x:0,y:560,size:220,color:'#ffffff',align:'center',maxw:720}); media.op({op:'frame'}); }"
}
```

mp4 会自动把音轨混进去，不需要额外参数。

## 动画常用套路

```js
// 进度条：36 帧从 0 走到满
const N = 36, W = 900, BAR_Y = 500, BAR_H = 60
for (let i = 0; i < N; i++) {
  const t = i / (N - 1)
  media.op({ op: 'clear', color: '#0b1b34' })
  media.op({ op: 'round_rect', x: 60, y: BAR_Y, w: W, h: BAR_H, r: 30, color: '#1f2b3d' })
  media.op({ op: 'round_rect', x: 60, y: BAR_Y, w: Math.max(BAR_H, W * t), h: BAR_H, r: 30, color: '#1f6feb' })
  media.op({ op: 'text', text: Math.round(t * 100) + '%', x: 0, y: BAR_Y + 100, size: 56, color: '#ffffff', align: 'center', maxw: 1020 })
  media.op({ op: 'frame' })
}
```

```js
// 弹跳小球：用正弦算位移，循环无缝
const N = 48, H = 720
for (let i = 0; i < N; i++) {
  const t = i / N
  const y = H - 160 - Math.abs(Math.sin(t * Math.PI * 2)) * 380
  media.op({ op: 'clear', color: '#101820' })
  media.op({ op: 'circle', cx: 360, cy: y, r: 60, color: '#3ddc84' })
  media.op({ op: 'frame' })
}
```

## 参数与限制

- `fps` 1~60，默认 12。gif 按 fps 换算每帧延迟（最小 2cs、最大 100cs）。
- `width` / `height` 上限 4096，mp4 的宽高会被强制取偶数（编码器要求）。
- mp4 需要至少一帧；`frame()` 一次都没调会直接报错。
- 生成大尺寸长视频很慢，先用 720x1280 / 24fps / 3 秒试，确认效果再放大。
- 返回文本里带帧数、fps、大小与绝对路径；路径原样发给用户，聊天里就会出视频卡片。