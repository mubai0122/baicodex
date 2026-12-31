import React, { useEffect, useState } from 'react';
import { AnimatePresence, motion } from 'motion/react';
import {
  BatteryCharging,
  CheckCircle2,
  Cpu,
  Hourglass,
  Pause,
  Play,
  Smartphone,
  Timer,
  Zap,
} from 'lucide-react';
import { useI18n, fmt } from '../i18n';
import { Reveal } from './ui/MotionPrimitives';

const conditionIcons = [Smartphone, Cpu, Smartphone, BatteryCharging];

export const MarathonSection: React.FC = () => {
  const { t } = useI18n();
  const m = t.marathon;
  const [hour, setHour] = useState(3.4);
  const [playing, setPlaying] = useState(false);

  const phases = m.phases;
  const idx = Math.max(
    0,
    phases.findIndex((p, i) => (i === phases.length - 1 ? hour <= p.end : hour >= p.start && hour < p.end)),
  );
  const active = phases[idx] || phases[0];
  const pct = (hour / 7.2) * 100;

  useEffect(() => {
    if (!playing) return;
    const id = window.setInterval(() => {
      setHour((h) => {
        if (h >= 7.2) {
          setPlaying(false);
          return 7.2;
        }
        return Math.min(7.2, Number((h + 0.035).toFixed(3)));
      });
    }, 45);
    return () => window.clearInterval(id);
  }, [playing]);

  const togglePlay = () => {
    if (hour >= 7.19) setHour(0);
    setPlaying((p) => !p);
  };

  return (
    <section id="marathon" className="marathon-section">
      <div className="marathon-bg-text" aria-hidden="true">7.2H</div>
      <div className="marathon-grid-bg" aria-hidden="true" />

      <div className="container marathon-inner">
        <div className="marathon-top">
          <Reveal className="marathon-copy">
            <div className="eyebrow-pill eyebrow-pill--dark">
              <span className="eyebrow-pill__dot" />
              {m.eyebrow}
            </div>
            <h2 className="section-title section-title--light">
              {m.title}
              <span className="marathon-big-number">{m.hours}</span>
              <span className="marathon-unit">{m.unit}</span>
              <em className="text-gradient">{m.titleEnd}</em>
            </h2>
            <p className="marathon-desc">{m.desc}</p>

            <div className="condition-grid">
              {m.conditions.map((c, i) => {
                const Icon = conditionIcons[i] || Timer;
                return (
                  <div className="condition-item" key={c.label}>
                    <Icon size={17} />
                    <div>
                      <span>{c.label}</span>
                      <strong>{c.value}</strong>
                    </div>
                  </div>
                );
              })}
            </div>
            <p className="marathon-disclaimer">{m.disclaimer}</p>
          </Reveal>
        </div>

        <Reveal className="mission-console" delay={0.1}>
          <div className="mission-console__top">
            <div className="mission-alive">
              <span className={`live-beacon ${playing ? 'is-running' : ''}`} />
              <span>{m.alive}</span>
            </div>
            <div className="mission-time-readouts">
              <div>
                <span>{m.elapsed}</span>
                <strong>{hour.toFixed(2)}{m.hoursShort}</strong>
              </div>
              <div>
                <span>{m.remaining}</span>
                <strong>{Math.max(0, 7.2 - hour).toFixed(2)}{m.hoursShort}</strong>
              </div>
              <button type="button" className="mission-play-btn" onClick={togglePlay}>
                {playing ? <Pause size={14} /> : <Play size={14} />}
                {playing ? m.pause : m.play}
              </button>
            </div>
          </div>

          <div className="timeline-scrubber">
            <div className="scrubber-head">
              <strong>{m.scrubTitle}</strong>
              <span>{m.scrubHint}</span>
            </div>

            <div className="timeline-track-wrap">
              <div className="timeline-segments">
                {phases.map((p, i) => {
                  const width = ((p.end - p.start) / 7.2) * 100;
                  const activeSeg = i === idx;
                  const passed = hour >= p.end;
                  return (
                    <button
                      type="button"
                      key={p.code}
                      style={{ width: `${width}%` }}
                      className={`timeline-segment ${activeSeg ? 'is-active' : ''} ${passed ? 'is-passed' : ''}`}
                      onClick={() => {
                        setPlaying(false);
                        setHour(p.start + 0.05);
                      }}
                    >
                      <span>0{i + 1}</span>
                    </button>
                  );
                })}
              </div>
              <div className="timeline-glow-line" style={{ width: `${pct}%` }} />
              <div className="timeline-knob" style={{ left: `${pct}%` }} />
              <input
                type="range"
                min={0}
                max={7.2}
                step={0.02}
                value={hour}
                onChange={(e) => {
                  setPlaying(false);
                  setHour(Number(e.target.value));
                }}
                className="timeline-range-input"
                aria-label={m.progressLabel}
              />
              <div className="timeline-ticks mono-label">
                {[0, 1, 2, 3, 4, 5, 6, 7].map((n) => (
                  <span key={n}>{n}h</span>
                ))}
                <span>7.2h</span>
              </div>
            </div>
          </div>

          <div className="phase-display">
            <AnimatePresence mode="wait">
              <motion.div
                key={`${idx}-${active.code}`}
                className="phase-card"
                initial={{ opacity: 0, y: 14, filter: 'blur(6px)' }}
                animate={{ opacity: 1, y: 0, filter: 'blur(0px)' }}
                exit={{ opacity: 0, y: -10, filter: 'blur(4px)' }}
                transition={{ duration: 0.3 }}
              >
                <div className="phase-card__left">
                  <div className="phase-code-row">
                    <span className="phase-code">{active.code}</span>
                    <span className="phase-range mono-label">
                      <Hourglass size={12} /> {active.range}
                    </span>
                  </div>
                  <h3>{active.title}</h3>
                  <p>{active.desc}</p>
                  <div className="phase-metric">
                    <Zap size={14} /> {active.metric}
                  </div>
                </div>
                <div className="phase-terminal">
                  <div className="phase-terminal__bar">
                    <span className="win-dots"><i /><i /><i /></span>
                    <span className="mono-label">live · agent.exec</span>
                  </div>
                  {active.logs.map((log, i) => (
                    <motion.div
                      key={log}
                      className="phase-log-line"
                      initial={{ opacity: 0, x: -8 }}
                      animate={{ opacity: 1, x: 0 }}
                      transition={{ delay: 0.12 + i * 0.16 }}
                    >
                      <span>$</span> {log}
                    </motion.div>
                  ))}
                  <div className="phase-log-ok">
                    <CheckCircle2 size={13} /> continuous · session #{1042 + idx}
                  </div>
                </div>
              </motion.div>
            </AnimatePresence>

            <div className="phase-dots" role="tablist" aria-label={m.scrubTitle}>
              {phases.map((p, i) => (
                <button
                  type="button"
                  role="tab"
                  aria-selected={i === idx}
                  key={p.code}
                  className={i === idx ? 'is-active' : ''}
                  onClick={() => {
                    setPlaying(false);
                    setHour(p.start + 0.05);
                  }}
                >
                  <span>{i + 1}</span>
                  <small>{p.range.split(' — ')[0]}</small>
                </button>
              ))}
            </div>
          </div>
        </Reveal>

        <div className="marathon-pillars">
          {m.pillars.map((p, i) => (
            <Reveal key={p.title} delay={i * 0.06} className="marathon-pillar">
              <span className="marathon-pillar__index mono-label">0{i + 1}</span>
              <h4>{p.title}</h4>
              <p>{p.desc}</p>
            </Reveal>
          ))}
        </div>
      </div>
    </section>
  );
};
