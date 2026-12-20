---
name: genaudio
description: 用 render_media 在设备上合成音轨并导出 wav，五种波形、ADSR 包络、颤音、回声、归一化都由代码控制，也能直接给 mp4 配音。要提示音、音效、铃声、程序化背景音时使用。
---

# 代码做音轨（genaudio）

不带 BaiAgent DSL 的运行时：调用 `render_media`，把 `format` 设成 `wav`。

## 何时用

- 提示音、音效、铃声、简单旋律与和弦。
- 给 mp4 配代码生成的背景音（`format: "mp4"` 时自动混流）。
- 需要可控波形的测试音频。

人声播报用 `generate_speech`。

## 骨架

```json
{
  "format": "wav",
  "ops": [
    {"op": "audio", "rate": 44100, "seconds": 2},
    {"op": "tone", "start": 0, "dur": 0.4, "hz": "A4", "wave": "sine", "gain": 0.5},
    {"op": "master", "peak": 0.95}
  ]
}
```

顺序固定：先 `audio` 建轨，再 `tone` 叠音，最后 `master` 收尾。`hz` 可以给数字或音名。

完整参数表与配方见本目录 `README.md`。

## 关键约束

- 没有音轨时 `tone` 无效，只会写提示。
- 叠加多个音可能超过 1.0，结尾务必 `master`。
- 时长上限 120 秒，采样率上限 192k。
- 返回文本里的绝对路径原样发给用户，聊天里会出音频卡片。