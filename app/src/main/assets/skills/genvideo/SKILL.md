---
name: genvideo
description: 用 render_media 逐帧画动画并导出 gif 或 mp4，帧率时长与每一帧的位移都由代码决定，mp4 可同时生成音轨并自动混流。要做程序化动画、进度条、粒子、循环动图或带声音的短片时使用。
---

# 代码做动画（genvideo）

不带 BaiAgent DSL 的运行时：调用 `render_media`，把 `format` 设成 `gif` 或 `mp4`。

## 何时用

- 程序化动画：加载条、数据生长、粒子、滚动文字、几何变换。
- 要精确帧率与时长（3 秒 24fps 的循环）。
- 要 mp4 且需要声音。

写实运镜用 `generate_video`，不要用这里。

## 骨架

```json
{
  "format": "mp4",
  "width": 720,
  "height": 1280,
  "fps": 24,
  "ops": [
    {"op": "audio", "rate": 44100, "seconds": 2},
    {"op": "tone", "start": 0, "dur": 0.4, "hz": "A4", "wave": "sine", "gain": 0.5},
    {"op": "master", "peak": 0.95},
    {"op": "clear", "color": "#0b1b34"},
    {"op": "frame"}
  ]
}
```

每画完一帧要调一次 `frame`。JS 路径可以用循环生成帧，ops 数组要自己把帧展开。op 清单见 `genimage/README.md`，动画细节见本目录 `README.md`。

## 关键约束

- 帧数上限 600。
- mp4 宽高会被强制取偶数。
- 没有 `frame` 的 mp4 调用会直接报错。
- 返回文本里的绝对路径原样发给用户，聊天里就出视频卡片。