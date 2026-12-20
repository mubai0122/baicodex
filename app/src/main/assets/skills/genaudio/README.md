# 代码做音轨（genaudio）

用 `render_media` 在设备上合成一段音轨并导出 `wav`。所有音符都由代码算，不调模型、不需要网络。

## 什么时候用

- 要**提示音 / 音效 / 铃声**：单音、和弦、琶音、简单旋律。
- 要给已有的 mp4 配一条**代码生成的背景音**（视频与音轨在一次调用里出）。
- 要一段**可控波形**的音频做测试（噪声、扫频、方波）。

要人声播报，用 `generate_speech`；要真实音乐，用外部音频来源。

## 三步

1. `audio` 建轨：`{op:'audio', rate:44100, seconds:4}`
2. `tone` 往轨道里叠音符：每次调用叠一个音，可以叠很多个
3. `master` 归一化收尾（可选但强烈建议）

```json
{
  "format": "wav",
  "ops": [
    {"op": "audio", "rate": 44100, "seconds": 3},
    {"op": "tone", "start": 0, "dur": 0.4, "hz": "C4", "wave": "sine", "gain": 0.5},
    {"op": "tone", "start": 0.4, "dur": 0.4, "hz": "E4", "wave": "sine", "gain": 0.5},
    {"op": "tone", "start": 0.8, "dur": 0.8, "hz": "G4", "wave": "sine", "gain": 0.5},
    {"op": "master", "peak": 0.95}
  ]
}
```

## op 参数

### audio 建轨

| 参数 | 默认 | 说明 |
|---|---|---|
| `rate` | 44100 | 采样率，钳到 4000~192000 |
| `seconds` | 4 | 时长，钳到 0.01~120 |

### tone 叠音

| 参数 | 默认 | 说明 |
|---|---|---|
| `start` | 0 | 起始秒 |
| `dur` | 0.5 | 时长秒，最小 0.01 |
| `hz` | 440 | 频率。数字或音名都行：`440` / `"A4"` / `"C#5"` / `"Eb3"` |
| `wave` | sine | `sine` / `square` / `saw` / `triangle` / `noise`（也认 sq / tri / sawtooth / random） |
| `gain` | 0.5 | 音量 |
| `attack` | 0.01 | 起音秒 |
| `decay` | 0.05 | 衰减秒 |
| `sustain` | 0.7 | 持续电平 0~1 |
| `release` | 0.1 | 释放秒 |
| `vib_hz` | 0 | 颤音频率 |
| `vib_depth` | 0 | 颤音深度 0~1 |

同一个时刻叠多个 `tone` 就是和弦；时间错开就是琶音。

### 后期

| op | 参数 | 说明 |
|---|---|---|
| `echo` | `delay` / `feedback` / `wet` | 回声，`delay` 默认 0.25 秒，`feedback` 钳到 0~0.95，`wet` 钳到 0~1 |
| `master` | `peak` | 归一化并软限幅，`peak` 钳到 0.05~1，默认 0.95 |
| `envelope` | `buckets` | 只读：返回波形包络采样，用来核对音量分布 |

## 音名对照

`C4` = 261.63、`A4` = 440、`C5` = 523.25。八度每 +1 频率翻倍。`#` 升半音、`b` 降半音。

## 常用配方

```js
// 马林巴式琶音：短起音 + 长释放
media.op({ op: 'audio', rate: 44100, seconds: 3 })
const notes = ['C4', 'E4', 'G4', 'C5']
notes.forEach((n, i) => {
  media.op({ op: 'tone', start: i * 0.25, dur: 0.6, hz: n, wave: 'triangle', gain: 0.45,
             attack: 0.005, decay: 0.1, sustain: 0.2, release: 0.45 })
})
media.op({ op: 'echo', delay: 0.28, feedback: 0.3, wet: 0.25 })
media.op({ op: 'master', peak: 0.9 })
```

```js
// 提示音「叮咚」：两声下行
media.op({ op: 'audio', seconds: 1 })
media.op({ op: 'tone', start: 0.0, dur: 0.3, hz: 'E5', wave: 'sine', gain: 0.6, release: 0.2 })
media.op({ op: 'tone', start: 0.22, dur: 0.5, hz: 'C5', wave: 'sine', gain: 0.5, release: 0.35 })
media.op({ op: 'master', peak: 0.95 })
```

```js
// 扫频：0.5 秒一个音，频率递增
media.op({ op: 'audio', seconds: 4 })
for (let i = 0; i < 8; i++) {
  media.op({ op: 'tone', start: i * 0.5, dur: 0.45, hz: 220 * Math.pow(2, i / 4),
             wave: 'square', gain: 0.3, sustain: 0.8, release: 0.05 })
}
media.op({ op: 'master', peak: 0.85 })
```

## 注意

- 一定要先 `audio` 再 `tone`；没有轨道时 `tone` 只会在提示里写「还没有音轨」，音频不会生成。
- `master` 之前电平可能过 1.0，多个音叠加会削顶；习惯性在每个调用的最后用 `master`。
- 时长上限 120 秒，采样率上限 192k：再大既慢又没意义。
- 只出音频用 `format: "wav"`；要配视频用 `format: "mp4"`，音轨会自动混进去。
- 产物是 PCM16 单声道 WAV，任何播放器都能放；返回文本里的绝对路径原样发给用户，聊天里会出音频卡片。