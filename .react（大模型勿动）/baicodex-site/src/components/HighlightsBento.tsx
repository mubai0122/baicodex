import React, { useEffect, useState } from 'react';
import { AnimatePresence, motion } from 'motion/react';
import {
  ArrowRight,
  Boxes,
  Check,
  CheckCircle2,
  Cpu,
  Globe,
  Layers,
  Lock,
  MemoryStick,
  Pause,
  Play,
  RotateCcw,
  Search,
  ShieldCheck,
  Sparkles,
  Terminal,
  Zap,
} from 'lucide-react';
import { useI18n, fmt } from '../i18n';
import { AccentId, ThemeMode } from '../types';
import { ModelMesh, ShapeId } from './ui/ModelMesh';
import { Reveal, SectionHeading, SpotlightCard } from './ui/MotionPrimitives';
import { LogoMark } from './ui/LogoMark';

const ACCENT_HEX: Record<AccentId, string> = {
  glacier: '#4f8cff',
  aurora: '#10b981',
  violet: '#8b5cf6',
  ember: '#f97316',
};

export const HighlightsBento: React.FC<{ theme: ThemeMode; accent: AccentId }> = ({ theme, accent }) => {
  const { t } = useI18n();
  const b = t.bento;

  // 1. Sandbox terminal
  const [cmdIdx, setCmdIdx] = useState(0);
  const [termRun, setTermRun] = useState(0);
  const activeCmd = b.sandbox.cmds[cmdIdx] || b.sandbox.cmds[0];

  // 2. Permissions
  const [permIdx, setPermIdx] = useState(1);
  const activePerm = b.permissions.modes[permIdx] || b.permissions.modes[0];

  // 3. Context compression
  const [rounds, setRounds] = useState(100);
  const rawTokens = rounds * 1520;
  const ratio = rounds <= 20 ? 1 - (rounds / 20) * 0.45 : 0.155 - Math.min(0.035, (rounds - 20) * 0.0003);
  const compTokens = Math.max(8000, Math.round(rawTokens * ratio));
  const savedPct = Math.round((1 - compTokens / rawTokens) * 100);

  // 4. Protocols
  const [protoIdx, setProtoIdx] = useState(0);

  // 5. Modeling
  const [shape, setShape] = useState<ShapeId>('turbine');
  const [autoRotate, setAutoRotate] = useState(true);

  // 6. Search
  const [engineIdx, setEngineIdx] = useState(1);
  const [importIdx, setImportIdx] = useState(0);

  useEffect(() => {
    // reset animation when language switches command text
    setTermRun((r) => r + 1);
  }, [cmdIdx]);

  const sourcePaths = [
    'M 184 34 C 268 34, 268 118, 396 118',
    'M 184 118 C 268 118, 268 118, 396 118',
    'M 184 202 C 268 202, 268 118, 396 118',
  ];

  return (
    <section id="features" className="section bento-section">
      <div className="container">
        <SectionHeading
          eyebrow={b.eyebrow}
          title={b.title}
          accent={b.titleAccent}
          desc={b.desc}
        />

        <div className="bento-grid">
          {/* 1. Linux Sandbox */}
          <Reveal className="bento-item bento-item--7">
            <SpotlightCard className="bento-card bento-card--sandbox">
              <div className="bento-card__head">
                <span className="bento-tag"><Terminal size={13} /> {b.sandbox.tag}</span>
                <h3>{b.sandbox.title}</h3>
                <p>{b.sandbox.desc}</p>
              </div>

              <div className="sandbox-window">
                <div className="sandbox-window__bar">
                  <span className="win-dots"><i /><i /><i /></span>
                  <span className="sandbox-window__title mono-label">proot@ubuntu24.04:~/workspace</span>
                  <button
                    type="button"
                    className="sandbox-replay"
                    onClick={() => setTermRun((r) => r + 1)}
                    title="Replay"
                  >
                    <RotateCcw size={12} />
                  </button>
                </div>

                <div className="sandbox-cmd-tabs" role="tablist" aria-label={b.sandbox.tryLabel}>
                  {b.sandbox.cmds.map((c, idx) => (
                    <button
                      type="button"
                      role="tab"
                      aria-selected={cmdIdx === idx}
                      key={c.id}
                      className={cmdIdx === idx ? 'is-active' : ''}
                      onClick={() => setCmdIdx(idx)}
                    >
                      {c.label}
                    </button>
                  ))}
                </div>

                <div className="sandbox-terminal" key={`${cmdIdx}-${termRun}`}>
                  <div className="terminal-cmd">
                    <span className="term-user">proot@android</span>
                    <span className="term-path">:~$</span>
                    <code>{activeCmd.cmd}</code>
                  </div>
                  {activeCmd.out.map((line, i) => (
                    <motion.div
                      key={line}
                      className={`terminal-line ${line.startsWith('✓') ? 'is-ok' : ''}`}
                      initial={{ opacity: 0, x: -6 }}
                      animate={{ opacity: 1, x: 0 }}
                      transition={{ delay: 0.2 + i * 0.22, duration: 0.35 }}
                    >
                      {line}
                    </motion.div>
                  ))}
                </div>
              </div>

              <p className="mini-hint">{b.sandbox.tryLabel}</p>
              <div className="chip-row">
                {b.sandbox.chips.map((chip) => (
                  <span className="soft-chip" key={chip}><ShieldCheck size={12} /> {chip}</span>
                ))}
              </div>
            </SpotlightCard>
          </Reveal>

          {/* 2. Permissions */}
          <Reveal className="bento-item bento-item--5" delay={0.06}>
            <SpotlightCard className="bento-card bento-card--perm">
              <div className="bento-card__head">
                <span className="bento-tag"><Zap size={13} /> {b.permissions.tag}</span>
                <h3>{b.permissions.title}</h3>
                <p>{b.permissions.desc}</p>
              </div>

              <div className="segmented-tabs perm-seg" role="tablist">
                {b.permissions.modes.map((m, idx) => (
                  <button
                    type="button"
                    role="tab"
                    aria-selected={permIdx === idx}
                    key={m.id}
                    className={permIdx === idx ? 'is-active' : ''}
                    onClick={() => setPermIdx(idx)}
                  >
                    {m.name}
                  </button>
                ))}
              </div>

              <AnimatePresence mode="wait">
                <motion.div
                  key={`${permIdx}-${activePerm.name}`}
                  className="perm-detail"
                  initial={{ opacity: 0, y: 8 }}
                  animate={{ opacity: 1, y: 0 }}
                  exit={{ opacity: 0, y: -8 }}
                  transition={{ duration: 0.22 }}
                >
                  <div className="perm-need">
                    <span>{b.permissions.needLabel}</span>
                    <strong>{activePerm.need}</strong>
                  </div>
                  <ul className="perm-cap-list">
                    {activePerm.caps.map((c) => (
                      <li key={c}><Check size={13} strokeWidth={2.8} /> {c}</li>
                    ))}
                  </ul>
                </motion.div>
              </AnimatePresence>

              <div className="perm-lanes">
                <div className="perm-lanes__label mono-label">{b.permissions.routeLabel}</div>
                {[
                  { name: b.permissions.laneNormal, idx: 0 },
                  { name: b.permissions.laneShizuku, idx: 1 },
                  { name: b.permissions.laneRoot, idx: 2 },
                ].map((lane) => {
                  const active = permIdx === lane.idx;
                  return (
                    <button
                      type="button"
                      key={lane.name}
                      onClick={() => setPermIdx(lane.idx)}
                      className={`perm-lane ${active ? 'is-active' : ''}`}
                    >
                      <span className="perm-lane__name">{lane.name}</span>
                      <span className="perm-lane__track">
                        <motion.span
                          className="perm-lane__packet"
                          animate={active ? { left: ['2%', '88%'] } : { left: '2%' }}
                          transition={active ? { duration: 1.4, repeat: Infinity, ease: 'easeInOut' } : { duration: 0.2 }}
                        />
                      </span>
                      {active && <span className="perm-lane__badge">{b.permissions.autoTag}</span>}
                    </button>
                  );
                })}
                <p className="perm-route-text"><ArrowRight size={12} /> {activePerm.route}</p>
              </div>
              <p className="footnote-text">{b.permissions.footnote}</p>
            </SpotlightCard>
          </Reveal>

          {/* 3. Context Compression */}
          <Reveal className="bento-item bento-item--5">
            <SpotlightCard className="bento-card bento-card--context">
              <div className="bento-card__head">
                <span className="bento-tag"><MemoryStick size={13} /> {b.context.tag}</span>
                <h3>{b.context.title}</h3>
                <p>{b.context.desc}</p>
              </div>

              <div className="context-sim">
                <div className="context-slider-head">
                  <span>{b.context.sliderLabel}</span>
                  <strong>{rounds} {t.bento.context.roundLabel}</strong>
                </div>
                <input
                  type="range"
                  min={10}
                  max={140}
                  value={rounds}
                  onChange={(e) => setRounds(Number(e.target.value))}
                  className="glow-range"
                  aria-label={b.context.sliderLabel}
                  style={{ ['--range-pct' as string]: `${((rounds - 10) / 130) * 100}%` }}
                />

                <div className="token-bars">
                  <div className="token-bar-row">
                    <div className="token-bar-label">
                      <span>{b.context.rawLabel}</span>
                      <code>{(rawTokens / 1000).toFixed(0)}k</code>
                    </div>
                    <div className="token-bar-track">
                      <div className="token-bar-fill token-bar-fill--raw" style={{ width: '100%' }} />
                    </div>
                  </div>
                  <div className="token-bar-row">
                    <div className="token-bar-label">
                      <span>{b.context.compressedLabel}</span>
                      <code>{(compTokens / 1000).toFixed(1)}k · -{savedPct}%</code>
                    </div>
                    <div className="token-bar-track">
                      <motion.div
                        className="token-bar-fill token-bar-fill--comp"
                        animate={{ width: `${(compTokens / rawTokens) * 100}%` }}
                        transition={{ type: 'spring', stiffness: 160, damping: 24 }}
                      />
                    </div>
                  </div>
                </div>

                <div className="anchor-block">
                  <span className="mini-label"><Lock size={11} /> {b.context.anchorTitle}</span>
                  <div className="anchor-chips">
                    {b.context.anchors.map((a, i) => (
                      <motion.span
                        key={a}
                        animate={{ boxShadow: ['0 0 0px rgba(0,0,0,0)', '0 0 18px rgba(79,140,255,0.28)', '0 0 0px rgba(0,0,0,0)'] }}
                        transition={{ duration: 2.4, repeat: Infinity, delay: i * 0.5 }}
                        className="anchor-chip"
                      >
                        <CheckCircle2 size={11} /> {a}
                      </motion.span>
                    ))}
                  </div>
                </div>

                <div className="context-tools-pill">
                  <Search size={13} />
                  <span>{b.context.findTool}</span>
                </div>
              </div>

              <div className="memory-note">
                <Sparkles size={15} />
                <div>
                  <strong>{b.context.memoryTitle}</strong>
                  <p>{b.context.memoryDesc}</p>
                </div>
              </div>
            </SpotlightCard>
          </Reveal>

          {/* 4. Protocols */}
          <Reveal className="bento-item bento-item--7" delay={0.06}>
            <SpotlightCard className="bento-card bento-card--protocols">
              <div className="bento-card__head">
                <span className="bento-tag"><Globe size={13} /> {b.protocols.tag}</span>
                <h3>{b.protocols.title}</h3>
                <p>{b.protocols.desc}</p>
              </div>

              <div className="protocol-visual">
                <div className="protocol-left">
                  {b.protocols.items.map((p, idx) => (
                    <button
                      type="button"
                      key={p.name}
                      className={`protocol-node ${protoIdx === idx ? 'is-active' : ''}`}
                      style={{ ['--node-color' as string]: p.color }}
                      onClick={() => setProtoIdx(idx)}
                    >
                      <span className="protocol-node__dot" />
                      <div>
                        <strong>{p.name}</strong>
                        <small>{p.sub}</small>
                      </div>
                      <ArrowRight size={14} />
                    </button>
                  ))}
                </div>

                <div className="protocol-core">
                  <div className="protocol-core__halo" />
                  <LogoMark size={56} />
                  <strong>Baicodex</strong>
                  <span className="mono-label">AGENT CORE</span>
                  <div className="protocol-active-sub">
                    <span style={{ background: b.protocols.items[protoIdx]?.color }} />
                    {b.protocols.items[protoIdx]?.sub}
                  </div>
                </div>

                <svg className="protocol-svg" viewBox="0 0 560 236" preserveAspectRatio="none" aria-hidden="true">
                  {sourcePaths.map((d, i) => (
                    <g key={d}>
                      <path
                        d={d}
                        fill="none"
                        stroke={i === protoIdx ? b.protocols.items[i].color : 'var(--border-strong)'}
                        strokeWidth={i === protoIdx ? 2 : 1.2}
                        strokeOpacity={i === protoIdx ? 0.75 : 0.5}
                      />
                      <circle r={i === protoIdx ? 4 : 2.5} fill={b.protocols.items[i].color} opacity={i === protoIdx ? 1 : 0.55}>
                        <animateMotion dur={i === protoIdx ? '1.8s' : '3.6s'} repeatCount="indefinite" path={d} />
                      </circle>
                    </g>
                  ))}
                </svg>
              </div>

              <div className="account-box">
                <div className="account-box__title">
                  <span className="new-badge">{t.sectionCommon.new}</span> {b.protocols.accountTitle}
                </div>
                <ul>
                  {b.protocols.accounts.map((a) => (
                    <li key={a}><Check size={13} /> {a}</li>
                  ))}
                </ul>
              </div>
              <div className="chip-row">
                {b.protocols.extras.map((e) => (
                  <span className="soft-chip" key={e}>{e}</span>
                ))}
              </div>
            </SpotlightCard>
          </Reveal>

          {/* 5. Native Modeling */}
          <Reveal className="bento-item bento-item--7">
            <SpotlightCard className="bento-card bento-card--modeling">
              <div className="modeling-copy">
                <span className="bento-tag"><Boxes size={13} /> {b.modeling.tag}</span>
                <h3>{b.modeling.title}</h3>
                <p>{b.modeling.desc}</p>

                <div className="benchmark-card">
                  <div className="benchmark-num">{b.modeling.benchmark}</div>
                  <div>
                    <strong>{b.modeling.benchmarkLabel}</strong>
                    <span>{b.modeling.cpuLabel}</span>
                  </div>
                </div>

                <div className="model-tools-list">
                  {b.modeling.tools.map((tool) => (
                    <span key={tool}><Cpu size={11} /> {tool}</span>
                  ))}
                </div>

                <div className="formats-block">
                  <span className="mini-label">{b.modeling.formatsTitle}</span>
                  <div className="chip-row chip-row--tight">
                    {b.modeling.formats.map((f) => (
                      <span key={f} className="format-chip">{f}</span>
                    ))}
                  </div>
                </div>
              </div>

              <div className="modeling-stage">
                <div className="modeling-stage__grid" aria-hidden="true" />
                <ModelMesh shape={shape} autoRotate={autoRotate} accent={ACCENT_HEX[accent]} theme={theme} />
                <div className="modeling-stage__top">
                  <span className="mono-label">MESH · .glb</span>
                  <button
                    type="button"
                    className={`mini-toggle ${autoRotate ? 'is-active' : ''}`}
                    onClick={() => setAutoRotate((v) => !v)}
                    title={b.modeling.autoRotate}
                  >
                    {autoRotate ? <Pause size={10} /> : <Play size={10} />}
                    {b.modeling.autoRotate}
                  </button>
                </div>
                <div className="modeling-shape-bar" role="group" aria-label={b.modeling.title}>
                  {b.modeling.shapes.map((s) => (
                    <button
                      type="button"
                      key={s.id}
                      className={shape === s.id ? 'is-active' : ''}
                      onClick={() => setShape(s.id as ShapeId)}
                    >
                      {s.label}
                    </button>
                  ))}
                </div>
                <div className="modeling-drag-hint">{b.modeling.dragHint}</div>
              </div>
            </SpotlightCard>
          </Reveal>

          {/* 6. Search + Import */}
          <Reveal className="bento-item bento-item--5" delay={0.06}>
            <SpotlightCard className="bento-card bento-card--search">
              <div className="bento-card__head">
                <span className="bento-tag"><Search size={13} /> {b.search.tag}</span>
                <h3>{b.search.title}</h3>
                <p>{b.search.desc}</p>
              </div>

              <div className="engine-cloud">
                {b.search.engines.map((eng, idx) => (
                  <button
                    type="button"
                    key={eng}
                    className={`engine-pill ${engineIdx === idx ? 'is-active' : ''}`}
                    onClick={() => setEngineIdx(idx)}
                  >
                    <span className="engine-dot" />
                    {eng}
                  </button>
                ))}
              </div>

              <div className="engine-status">
                <div className="engine-status__query">
                  <Search size={13} />
                  <span>{b.search.engines[engineIdx]}</span>
                  <span className="free-key-badge">{b.search.freeBadge}</span>
                </div>
                <div className="engine-status__bars">
                  <motion.i animate={{ width: ['35%', '92%', '55%'] }} transition={{ duration: 2.8, repeat: Infinity }} />
                  <motion.i animate={{ width: ['65%', '40%', '78%'] }} transition={{ duration: 3.1, repeat: Infinity }} />
                </div>
              </div>

              <div className="import-box">
                <h4><Layers size={15} /> {b.search.importTitle}</h4>
                <p>{b.search.importDesc}</p>
                <div className="import-sources">
                  {b.search.sources.map((src, idx) => (
                    <button
                      type="button"
                      key={src}
                      className={`import-source import-source--${idx} ${importIdx === idx ? 'is-active' : ''}`}
                      onClick={() => setImportIdx(idx)}
                    >
                      {src}
                    </button>
                  ))}
                  <motion.span
                    className="import-arrow"
                    animate={{ x: [0, 4, 0] }}
                    transition={{ duration: 1.5, repeat: Infinity }}
                  >
                    <ArrowRight size={15} />
                  </motion.span>
                  <span className="import-target">
                    <LogoMark size={22} glow={false} />
                    <small>+ Tag</small>
                  </span>
                </div>
                <small className="import-detail">{b.search.importDetail}</small>
              </div>
              <p className="footnote-text">{b.search.webTool}</p>
            </SpotlightCard>
          </Reveal>
        </div>
      </div>
    </section>
  );
};
