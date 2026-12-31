import React, { useEffect, useMemo, useRef, useState } from 'react';
import { AnimatePresence, motion } from 'motion/react';
import {
  BatteryFull,
  Box,
  Check,
  CheckCircle2,
  ChevronRight,
  Cpu,
  Home,
  Music2,
  Pause,
  Play,
  RotateCcw,
  Send,
  ShieldCheck,
  Signal,
  Sparkles,
  Terminal,
  Thermometer,
  Wifi,
  Wrench,
} from 'lucide-react';
import { useI18n, fmt } from '../i18n';
import { AccentId, ThemeMode } from '../types';
import { ModelMesh, ShapeId } from './ui/ModelMesh';

interface TaskPhoneProps {
  theme: ThemeMode;
  accent: AccentId;
}

const ACCENT_HEX: Record<AccentId, string> = {
  glacier: '#4f8cff',
  aurora: '#10b981',
  violet: '#8b5cf6',
  ember: '#f97316',
};

export const TaskPhone: React.FC<TaskPhoneProps> = ({ theme, accent }) => {
  const { t } = useI18n();
  const [scenarioIdx, setScenarioIdx] = useState(0);
  const [customPrompt, setCustomPrompt] = useState<string | null>(null);
  const [input, setInput] = useState('');
  const [perm, setPerm] = useState<'normal' | 'shizuku' | 'root'>('shizuku');
  const [stage, setStage] = useState(0); // 0..4 running step, 5 complete
  const [paused, setPaused] = useState(false);
  const [speed, setSpeed] = useState(1);
  const [autoStarted, setAutoStarted] = useState(false);
  const bodyRef = useRef<HTMLDivElement>(null);

  const scenario = t.phone.scenarios[scenarioIdx] || t.phone.scenarios[0];
  const done = stage >= scenario.steps.length;
  const activeStep = done ? scenario.steps.length - 1 : stage;

  useEffect(() => {
    const id = window.setTimeout(() => {
      setAutoStarted(true);
      setPaused(false);
    }, 650);
    return () => window.clearTimeout(id);
  }, []);

  useEffect(() => {
    if (!autoStarted || paused || done) return;
    const id = window.setTimeout(() => {
      setStage((s) => Math.min(scenario.steps.length, s + 1));
    }, 1150 / speed);
    return () => window.clearTimeout(id);
  }, [autoStarted, paused, done, stage, speed, scenario.steps.length]);

  useEffect(() => {
    const el = bodyRef.current;
    if (el) el.scrollTo({ top: el.scrollHeight, behavior: 'smooth' });
  }, [stage, scenarioIdx]);

  const runScenario = (idx: number, custom: string | null = null) => {
    setScenarioIdx(idx);
    setCustomPrompt(custom);
    setStage(0);
    setPaused(false);
    setAutoStarted(true);
  };

  const submitCustom = (e: React.FormEvent) => {
    e.preventDefault();
    const text = input.trim();
    if (!text) {
      runScenario(scenarioIdx, null);
      return;
    }
    const lower = text.toLowerCase();
    let next = 0;
    if (/(空调|米家|音乐|放歌|ac\b|music|home|米家)/i.test(text)) next = 3;
    else if (/(闪退|报错|崩溃|bug|crash|error|修复|定位)/i.test(text)) next = 2;
    else if (/(exe|linux|gcc|c\+\+|rust|apt|ubuntu|脚本)/i.test(lower + text)) next = 1;
    runScenario(next, text);
    setInput('');
  };

  const permRouteLabel = useMemo(() => {
    if (perm === 'root') return 'su · shell · screencap';
    if (perm === 'shizuku') return 'shizuku · proot';
    return 'a11y · sandbox';
  }, [perm]);

  return (
    <div className="phone-widget">
      <div className="phone-bezel">
        <div className="phone-screen">
          <div className="phone-statusbar">
            <span>09:41</span>
            <span className="phone-notch" />
            <span className="phone-status-icons">
              <Signal size={11} />
              <Wifi size={11} />
              <BatteryFull size={13} />
            </span>
          </div>

          <div className="phone-appbar">
            <div className="phone-appbar__title">
              <span className="phone-avatar">
                <Sparkles size={12} />
              </span>
              <div>
                <strong>{t.phone.header}</strong>
                <span>{t.phone.session}</span>
              </div>
            </div>
            <span className={`phone-live-pill ${done ? 'is-done' : ''}`}>
              <i />
              {done ? t.phone.statusDone : paused ? t.phone.statusReady : t.phone.statusRunning}
            </span>
          </div>

          <div className="phone-perm-row" role="group" aria-label={t.phone.permLabel}>
            {(['normal', 'shizuku', 'root'] as const).map((p) => (
              <button
                type="button"
                key={p}
                className={perm === p ? 'is-active' : ''}
                onClick={() => setPerm(p)}
              >
                {p === 'normal' ? <ShieldCheck size={10} /> : p === 'shizuku' ? <Wrench size={10} /> : <Cpu size={10} />}
                {t.phone.perms[p]}
              </button>
            ))}
          </div>

          <div className="phone-scroll" ref={bodyRef}>
            <div className="phone-user-bubble">
              {customPrompt || scenario.prompt}
            </div>

            <div className="phone-agent-card">
              <div className="phone-agent-card__head">
                <span>
                  <Terminal size={11} /> {t.phone.sandboxLabel}
                </span>
                <span className="phone-route-tag">{permRouteLabel}</span>
              </div>

              <div className="phone-steps">
                {scenario.steps.map((s, i) => {
                  const isDone = done || i < stage;
                  const isCurrent = !done && i === activeStep;
                  return (
                    <div
                      key={`${scenario.id}-${i}`}
                      className={`phone-step ${isDone ? 'is-done' : ''} ${isCurrent ? 'is-current' : ''}`}
                    >
                      <span className="phone-step__icon">
                        {isDone ? (
                          <Check size={10} strokeWidth={3} />
                        ) : isCurrent ? (
                          <span className="mini-spinner" />
                        ) : (
                          <span className="mini-dot" />
                        )}
                      </span>
                      <div className="phone-step__body">
                        <code>{s.tool}</code>
                        <p>{s.text}</p>
                      </div>
                    </div>
                  );
                })}
              </div>

              <div className="phone-context-bar">
                <span>
                  <Sparkles size={10} /> {t.phone.contextKept}
                </span>
                <span>{fmt(t.phone.rounds, { n: (scenarioIdx + 2) * 26 + stage * 7 })}</span>
              </div>
            </div>

            <AnimatePresence>
              {done && (
                <motion.div
                  className="phone-result-wrap"
                  initial={{ opacity: 0, y: 16, scale: 0.97 }}
                  animate={{ opacity: 1, y: 0, scale: 1 }}
                  transition={{ type: 'spring', stiffness: 280, damping: 24 }}
                >
                  <div className="phone-terminal-mini">
                    {scenario.terminal.map((line, idx) => (
                      <motion.div
                        key={line}
                        initial={{ opacity: 0, x: -6 }}
                        animate={{ opacity: 1, x: 0 }}
                        transition={{ delay: idx * 0.12 }}
                      >
                        <span className="term-prompt">›</span> {line}
                      </motion.div>
                    ))}
                  </div>

                  <div className={`phone-result-card phone-result-card--${scenario.resultKind}`}>
                    <div className="phone-result-visual">
                      {scenario.resultKind === 'model' && (
                        <ModelMesh
                          shape="turbine"
                          autoRotate
                          accent={ACCENT_HEX[accent]}
                          theme={theme}
                        />
                      )}
                      {scenario.resultKind === 'terminal' && (
                        <div className="result-badge-icon">
                          <Terminal size={26} />
                        </div>
                      )}
                      {scenario.resultKind === 'ui' && (
                        <div className="ui-wire-mini">
                          <span />
                          <i />
                          <b>
                            <Check size={10} />
                          </b>
                        </div>
                      )}
                      {scenario.resultKind === 'home' && (
                        <div className="home-icons-mini">
                          <Music2 size={20} />
                          <Thermometer size={20} />
                          <Home size={20} />
                        </div>
                      )}
                    </div>
                    <div className="phone-result-info">
                      <span className="phone-result-tag">
                        <CheckCircle2 size={10} /> {t.phone.resultTag}
                      </span>
                      <strong>{scenario.resultTitle}</strong>
                      <small>{scenario.resultMeta}</small>
                    </div>
                  </div>
                </motion.div>
              )}
            </AnimatePresence>
          </div>

          <div className="phone-controls-bar">
            <div className="phone-scenario-chips" role="tablist" aria-label={t.phone.scenarioLabel}>
              {t.phone.scenarios.map((sc, idx) => (
                <button
                  type="button"
                  role="tab"
                  aria-selected={scenarioIdx === idx && !customPrompt}
                  key={sc.id}
                  className={`${scenarioIdx === idx && !customPrompt ? 'is-active' : ''}`}
                  onClick={() => runScenario(idx)}
                >
                  {sc.short}
                </button>
              ))}
            </div>

            <div className="phone-play-controls">
              <button
                type="button"
                className="phone-icon-btn"
                onClick={() => runScenario(scenarioIdx, customPrompt)}
                title={t.phone.replay}
                aria-label={t.phone.replay}
              >
                <RotateCcw size={12} />
              </button>
              <button
                type="button"
                className="phone-icon-btn"
                onClick={() => {
                  if (done) runScenario(scenarioIdx, customPrompt);
                  else setPaused((p) => !p);
                }}
                title={paused || done ? t.phone.play : t.phone.pause}
                aria-label={paused || done ? t.phone.play : t.phone.pause}
              >
                {paused || done ? <Play size={12} /> : <Pause size={12} />}
              </button>
              <button
                type="button"
                className="phone-speed-btn"
                onClick={() => setSpeed((s) => (s === 1 ? 1.5 : s === 1.5 ? 2 : 1))}
                title={t.phone.speed}
              >
                {speed}x
              </button>
              <div className="phone-progress-mini">
                <span style={{ width: `${((done ? 5 : stage) / 5) * 100}%` }} />
              </div>
              <ChevronRight size={12} className="phone-muted-icon" />
              {scenario.resultKind === 'model' && <Box size={11} className="phone-muted-icon" />}
            </div>

            <form className="phone-composer" onSubmit={submitCustom}>
              <input
                value={input}
                onChange={(e) => setInput(e.target.value)}
                placeholder={t.phone.inputPlaceholder}
                aria-label={t.phone.inputPlaceholder}
              />
              <button type="submit" aria-label={t.phone.send} title={t.phone.send}>
                <Send size={12} />
              </button>
            </form>
          </div>
        </div>
      </div>
    </div>
  );
};
