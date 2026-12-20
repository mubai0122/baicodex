//! Audio synthesis and WAV writing.
//!
//! A track is built by summing voices into a float buffer, then a master pass applies
//! soft clipping and normalizes. Keeping everything in f32 until the final PCM16
//! conversion avoids clipping artefacts when many voices overlap.

/// Oscillator shapes available to scripts.
#[derive(Clone, Copy, PartialEq, Eq, Debug)]
pub enum Wave {
    Sine,
    Square,
    Saw,
    Triangle,
    Noise,
}

impl Wave {
    /// Parse the script-facing name; unknown values fall back to sine.
    pub fn parse(s: &str) -> Wave {
        match s.trim().to_ascii_lowercase().as_str() {
            "square" | "sq" => Wave::Square,
            "saw" | "sawtooth" => Wave::Saw,
            "triangle" | "tri" => Wave::Triangle,
            "noise" | "random" => Wave::Noise,
            _ => Wave::Sine,
        }
    }

    /// Sample at normalized phase `t` in [0,1). `seed` makes noise deterministic so a
    /// re-run of the same script produces byte identical audio.
    #[inline]
    pub fn at(self, t: f32, seed: u32) -> f32 {
        let t = t - t.floor();
        match self {
            Wave::Sine => (t * std::f32::consts::TAU).sin(),
            Wave::Square => {
                if t < 0.5 {
                    1.0
                } else {
                    -1.0
                }
            }
            Wave::Saw => 2.0 * t - 1.0,
            Wave::Triangle => 4.0 * (t - 0.5).abs() - 1.0,
            Wave::Noise => {
                // xorshift on the phase so the value is stable per sample index.
                let mut x = (t * 4294967296.0) as u32 ^ seed.wrapping_mul(2654435761);
                x ^= x << 13;
                x ^= x >> 17;
                x ^= x << 5;
                (x as f32 / u32::MAX as f32) * 2.0 - 1.0
            }
        }
    }
}

/// A mixed stereo-capable track held in mono f32 until export.
pub struct Track {
    pub rate: u32,
    pub samples: Vec<f32>,
}

/// Attack / decay envelope instruction for a single note.
#[derive(Clone, Copy)]
pub struct Adsr {
    pub attack: f32,
    pub decay: f32,
    pub sustain: f32,
    pub release: f32,
}

impl Default for Adsr {
    fn default() -> Self {
        // Short attack, quick decay to a long sustain so plucks and pads both work.
        Adsr { attack: 0.01, decay: 0.1, sustain: 0.7, release: 0.2 }
    }
}

impl Adsr {
    /// Envelope gain at `t` seconds into a note of `dur` seconds.
    pub fn gain(&self, t: f32, dur: f32) -> f32 {
        if t < 0.0 || t > dur {
            return 0.0;
        }
        let a = self.attack.max(1e-4);
        let d = self.decay.max(1e-4);
        let r = self.release.max(1e-4);
        let sustain_start = a + d;
        let release_start = (dur - r).max(sustain_start);
        if t < a {
            t / a
        } else if t < sustain_start {
            1.0 - (1.0 - self.sustain) * ((t - a) / d)
        } else if t < release_start {
            self.sustain
        } else {
            self.sustain * (1.0 - (t - release_start) / r).max(0.0)
        }
    }
}

impl Track {
    /// Allocate a silent track of `seconds` length.
    pub fn new(rate: u32, seconds: f32) -> Track {
        let rate = rate.clamp(8000, 192_000);
        let n = ((seconds.max(0.0)) * rate as f32).round() as usize;
        Track { rate, samples: vec![0.0; n] }
    }

    /// Number of samples currently allocated.
    pub fn len(&self) -> usize {
        self.samples.len()
    }

    pub fn is_empty(&self) -> bool {
        self.samples.is_empty()
    }

    /// Sum one oscillator note into the buffer.
    ///
    /// `hz` is the base frequency, `vibrato_hz`/`vibrato_depth` add pitch wobble,
    /// `gain` scales the voice and `pan` is ignored for mono output.
    #[allow(clippy::too_many_arguments)]
    pub fn tone(
        &mut self,
        start: f32,
        dur: f32,
        hz: f32,
        wave: Wave,
        gain: f32,
        env: Adsr,
        vibrato_hz: f32,
        vibrato_depth: f32,
    ) {
        if hz <= 0.0 || dur <= 0.0 || gain <= 0.0 {
            return;
        }
        let s0 = ((start.max(0.0)) * self.rate as f32).round() as usize;
        let n = (dur * self.rate as f32).round() as usize;
        if s0 >= self.samples.len() {
            return;
        }
        let end = (s0 + n).min(self.samples.len());
        let mut phase = 0.0f32;
        for i in s0..end {
            let t = (i - s0) as f32 / self.rate as f32;
            // Vibrato modulates instantaneous frequency, so integrate the phase.
            let f = if vibrato_depth > 0.0 {
                hz * (1.0 + vibrato_depth * (t * vibrato_hz * std::f32::consts::TAU).sin())
            } else {
                hz
            };
            phase += f / self.rate as f32;
            let s = wave.at(phase, i as u32) * env.gain(t, dur) * gain;
            self.samples[i] += s;
        }
    }

    /// Mix a ready-made buffer in at a sample offset, used for echo and layering.
    pub fn mix(&mut self, other: &[f32], offset_samples: usize, gain: f32) {
        for (i, s) in other.iter().enumerate() {
            let dst = offset_samples + i;
            if dst >= self.samples.len() {
                break;
            }
            self.samples[dst] += s * gain;
        }
    }

    /// Simple feedback delay: repeats the track over itself with decaying gain.
    pub fn echo(&mut self, delay_sec: f32, feedback: f32, wet: f32) {
        let d = (delay_sec * self.rate as f32).round() as usize;
        if d == 0 || d >= self.samples.len() {
            return;
        }
        let dry = self.samples.clone();
        let mut fb = 1.0f32;
        let mut off = d;
        while off < self.samples.len() && fb > 0.01 {
            for i in 0..dry.len() {
                let dst = i + off;
                if dst >= self.samples.len() {
                    break;
                }
                self.samples[dst] += dry[i] * wet * fb;
            }
            fb *= feedback;
            off += d;
        }
    }

    /// Normalize to the given peak and apply a soft limiter so nothing clips.
    pub fn master(&mut self, peak: f32) {
        let mut max = 0.0f32;
        for s in &self.samples {
            max = max.max(s.abs());
        }
        if max <= 1e-6 {
            return;
        }
        let k = peak.clamp(0.0, 1.0) / max;
        for s in &mut self.samples {
            // tanh keeps transients rounded instead of harshly truncated.
            *s = (*s * k).tanh();
        }
    }

    /// Encode as 16-bit PCM mono WAV.
    pub fn wav(&self) -> Vec<u8> {
        let n = self.samples.len();
        let data_len = (n * 2) as u32;
        let mut out = Vec::with_capacity(44 + n * 2);
        out.extend_from_slice(b"RIFF");
        out.extend_from_slice(&(36 + data_len).to_le_bytes());
        out.extend_from_slice(b"WAVE");
        out.extend_from_slice(b"fmt ");
        out.extend_from_slice(&16u32.to_le_bytes());
        out.extend_from_slice(&1u16.to_le_bytes());
        out.extend_from_slice(&1u16.to_le_bytes());
        out.extend_from_slice(&self.rate.to_le_bytes());
        out.extend_from_slice(&(self.rate * 2).to_le_bytes());
        out.extend_from_slice(&2u16.to_le_bytes());
        out.extend_from_slice(&16u16.to_le_bytes());
        out.extend_from_slice(b"data");
        out.extend_from_slice(&data_len.to_le_bytes());
        for s in &self.samples {
            let v = (s.clamp(-1.0, 1.0) * 32767.0).round() as i16;
            out.extend_from_slice(&v.to_le_bytes());
        }
        out
    }

    /// Peak amplitude, used by the UI to draw a normalized waveform.
    pub fn peak(&self) -> f32 {
        self.samples.iter().fold(0.0f32, |a, s| a.max(s.abs()))
    }

    /// Downsample to `buckets` min/max pairs for waveform rendering. Returns one
    /// signed amplitude per bucket in [-1, 1], taken as the max absolute value so
    /// quiet passages still register.
    pub fn envelope(&self, buckets: usize) -> Vec<f32> {
        if self.samples.is_empty() || buckets == 0 {
            return Vec::new();
        }
        let per = (self.samples.len() as f32 / buckets as f32).max(1.0);
        let mut out = Vec::with_capacity(buckets);
        for b in 0..buckets {
            let s0 = (b as f32 * per) as usize;
            let s1 = (((b + 1) as f32 * per) as usize).min(self.samples.len());
            let mut m = 0.0f32;
            for i in s0..s1 {
                m = m.max(self.samples[i].abs());
            }
            out.push(m);
        }
        let peak = self.peak();
        if peak > 1e-6 {
            for v in &mut out {
                *v /= peak;
            }
        }
        out
    }
}

/// Note name to frequency: `A4` = 440 Hz, `C#5`, `Eb3` accepted.
pub fn note_hz(name: &str) -> Option<f32> {
    let s = name.trim();
    let bytes = s.as_bytes();
    if bytes.is_empty() {
        return None;
    }
    let semitone = match bytes[0].to_ascii_uppercase() {
        b'C' => 0,
        b'D' => 2,
        b'E' => 4,
        b'F' => 5,
        b'G' => 7,
        b'A' => 9,
        b'B' => 11,
        _ => return None,
    };
    let mut i = 1;
    let mut acc = 0i32;
    while i < bytes.len() && (bytes[i] == b'#' || bytes[i] == b'b') {
        acc += if bytes[i] == b'#' { 1 } else { -1 };
        i += 1;
    }
    let octave: i32 = s[i..].parse().ok()?;
    // MIDI note 69 is A4 (440 Hz); C4 is 60 in the scientific pitch notation.
    let midi = (octave + 1) * 12 + semitone + acc;
    Some(440.0 * 2f32.powf((midi as f32 - 69.0) / 12.0))
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn wave_parse_accepts_names() {
        assert_eq!(Wave::parse("square"), Wave::Square);
        assert_eq!(Wave::parse("TRI"), Wave::Triangle);
        assert_eq!(Wave::parse("nope"), Wave::Sine);
    }

    #[test]
    fn sine_is_zero_at_phase_zero() {
        assert!(Wave::Sine.at(0.0, 0).abs() < 1e-4);
        assert!((Wave::Sine.at(0.25, 0) - 1.0).abs() < 1e-3);
    }

    #[test]
    fn noise_is_deterministic_for_same_phase() {
        let a = Wave::Noise.at(0.3, 7);
        let b = Wave::Noise.at(0.3, 7);
        assert!((a - b).abs() < 1e-6);
    }

    #[test]
    fn note_hz_matches_concert_pitch() {
        assert!((note_hz("A4").unwrap() - 440.0).abs() < 0.01);
        assert!((note_hz("A3").unwrap() - 220.0).abs() < 0.01);
        assert!((note_hz("C4").unwrap() - 261.63).abs() < 0.1);
        assert!((note_hz("C#4").unwrap() - 277.18).abs() < 0.1);
        assert!(note_hz("H4").is_none());
    }

    #[test]
    fn track_length_matches_seconds() {
        let t = Track::new(8000, 0.5);
        assert_eq!(t.len(), 4000);
        assert!(!t.is_empty());
    }

    #[test]
    fn tone_writes_nonzero_samples() {
        let mut t = Track::new(8000, 0.2);
        t.tone(0.0, 0.2, 440.0, Wave::Sine, 1.0, Adsr::default(), 0.0, 0.0);
        assert!(t.peak() > 0.5);
    }

    #[test]
    fn adsr_reaches_zero_after_release() {
        let e = Adsr { attack: 0.01, decay: 0.05, sustain: 0.8, release: 0.1 };
        assert_eq!(e.gain(0.5, 0.2), 0.0);
        assert!(e.gain(0.005, 0.2) > 0.0);
    }

    #[test]
    fn wav_header_is_valid() {
        let mut t = Track::new(8000, 0.1);
        t.tone(0.0, 0.1, 220.0, Wave::Sine, 1.0, Adsr::default(), 0.0, 0.0);
        let w = t.wav();
        assert_eq!(&w[0..4], b"RIFF");
        assert_eq!(&w[8..12], b"WAVE");
        assert_eq!(&w[36..40], b"data");
        // 0.1s at 8000 Hz mono 16-bit = 1600 bytes of samples plus 44 byte header.
        assert_eq!(w.len(), 44 + 1600);
    }

    #[test]
    fn envelope_normalizes_to_one() {
        let mut t = Track::new(8000, 0.1);
        t.tone(0.0, 0.1, 300.0, Wave::Square, 1.0, Adsr::default(), 0.0, 0.0);
        let e = t.envelope(10);
        assert_eq!(e.len(), 10);
        assert!(e.iter().all(|v| *v <= 1.0 + 1e-5));
        assert!(e.iter().any(|v| *v > 0.5));
    }

    #[test]
    fn echo_adds_repeats() {
        let mut t = Track::new(8000, 0.5);
        t.samples[0] = 1.0;
        t.echo(0.05, 0.5, 0.5);
        // Second copy lands 400 samples later.
        assert!(t.samples[400].abs() > 0.1);
    }
}