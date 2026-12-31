import React, { useEffect, useState } from 'react';
import { AnimatePresence, motion } from 'motion/react';
import {
  ArrowRight,
  Box,
  Check,
  CheckCircle2,
  FileCode2,
  FolderTree,
  Hammer,
  Lock,
  Play,
  RotateCcw,
  ShieldAlert,
  ShieldCheck,
  Terminal,
} from 'lucide-react';
import { useI18n } from '../i18n';
import { Reveal, SectionHeading, SpotlightCard } from './ui/MotionPrimitives';

export const BuildSection: React.FC = () => {
  const { t } = useI18n();
  const b = t.build;
  const [tplIdx, setTplIdx] = useState(0);
  const [buildState, setBuildState] = useState<'idle' | 'running' | 'done'>('idle');
  const [visibleLogs, setVisibleLogs] = useState(0);
  const [guardIdx, setGuardIdx] = useState(0);

  const tpl = b.templates[tplIdx] || b.templates[0];

  useEffect(() => {
    setBuildState('idle');
    setVisibleLogs(0);
  }, [tplIdx]);

  useEffect(() => {
    if (buildState !== 'running') return;
    if (visibleLogs >= tpl.logs.length) {
      const doneTimer = window.setTimeout(() => setBuildState('done'), 360);
      return () => window.clearTimeout(doneTimer);
    }
    const id = window.setTimeout(() => setVisibleLogs((n) => n + 1), 520);
    return () => window.clearTimeout(id);
  }, [buildState, visibleLogs, tpl.logs.length]);

  const startBuild = () => {
    setVisibleLogs(0);
    setBuildState('running');
  };

  const pipelineIcons = [Box, Hammer, FileCode2, Terminal, CheckCircle2];

  return (
    <section id="build" className="section build-section">
      <div className="container">
        <SectionHeading
          eyebrow={b.eyebrow}
          title={b.title}
          accent={b.titleAccent}
          desc={b.desc}
        />

        <Reveal className="pipeline-strip">
          {b.pipeline.map((step, i) => {
            const Icon = pipelineIcons[i] || Box;
            return (
              <React.Fragment key={step.title}>
                <div className={`pipeline-step ${i === 4 ? 'is-final' : ''}`}>
                  <span className="pipeline-step__icon"><Icon size={20} /></span>
                  <strong>{step.title}</strong>
                  <small>{step.sub}</small>
                </div>
                {i < b.pipeline.length - 1 && (
                  <div className="pipeline-connector" aria-hidden="true">
                    <ArrowRight size={18} />
                  </div>
                )}
              </React.Fragment>
            );
          })}
        </Reveal>

        <Reveal className="build-studio" delay={0.08}>
          <div className="build-studio__topbar">
            <div>
              <span className="bento-tag"><Hammer size={13} /> {b.leftTitle}</span>
              <p>{b.leftSub}</p>
            </div>
            <span className="proot-badge mono-label">proot · Ubuntu 24.04 LTS</span>
          </div>

          <div className="build-studio__tabs" role="tablist" aria-label={b.templateLabel}>
            {b.templates.map((item, idx) => (
              <button
                type="button"
                role="tab"
                aria-selected={tplIdx === idx}
                key={item.id}
                className={tplIdx === idx ? 'is-active' : ''}
                onClick={() => setTplIdx(idx)}
              >
                {item.label}
              </button>
            ))}
          </div>

          <div className="build-studio__grid">
            <div className="build-files-pane">
              <AnimatePresence mode="wait">
                <motion.div
                  key={`${tpl.id}-desc`}
                  initial={{ opacity: 0, y: 6 }}
                  animate={{ opacity: 1, y: 0 }}
                  exit={{ opacity: 0, y: -6 }}
                  transition={{ duration: 0.2 }}
                >
                  <h4>{tpl.name}</h4>
                  <p className="build-tpl-desc">{tpl.desc}</p>
                </motion.div>
              </AnimatePresence>

              <div className="file-tree-box">
                <div className="file-tree-box__head mono-label">
                  <FolderTree size={13} /> {b.filesLabel}
                </div>
                <AnimatePresence mode="wait">
                  <motion.pre
                    key={`${tpl.id}-files`}
                    initial={{ opacity: 0 }}
                    animate={{ opacity: 1 }}
                    exit={{ opacity: 0 }}
                    transition={{ duration: 0.18 }}
                  >
                    {tpl.files.map((f, idx) => (
                      <div key={idx} className={f.endsWith('/') ? 'tree-dir' : ''}>
                        {f}
                      </div>
                    ))}
                  </motion.pre>
                </AnimatePresence>
              </div>

              <div className="wrapper-inline-note">
                <CheckCircle2 size={15} />
                <span>{b.wrapperDesc}</span>
              </div>
            </div>

            <div className="build-exec-pane">
              <div className="exec-terminal">
                <div className="exec-terminal__bar">
                  <span className="win-dots"><i /><i /><i /></span>
                  <span className="mono-label">linux_shell · {b.leftTitle.toLowerCase()}</span>
                  <ShieldCheck size={13} />
                </div>

                <div className="exec-terminal__body">
                  <div className="exec-cmd">
                    <span className="term-user">baicodex@proot</span>
                    <span>:/project$</span>
                    <code>{tpl.cmd}</code>
                  </div>

                  {buildState !== 'idle' && (
                    <div className="exec-logs">
                      {tpl.logs.slice(0, buildState === 'done' ? tpl.logs.length : visibleLogs).map((l) => (
                        <motion.div
                          key={l}
                          initial={{ opacity: 0, x: -6 }}
                          animate={{ opacity: 1, x: 0 }}
                          className="exec-log-line"
                        >
                          {l}
                        </motion.div>
                      ))}
                      {buildState === 'running' && <span className="terminal-cursor" />}
                    </div>
                  )}

                  {buildState === 'done' && (
                    <motion.div
                      className="apk-ready-card"
                      initial={{ opacity: 0, scale: 0.95, y: 8 }}
                      animate={{ opacity: 1, scale: 1, y: 0 }}
                    >
                      <span className="apk-ready-icon"><Box size={22} /></span>
                      <div>
                        <strong>{b.buildOk}</strong>
                        <p>{b.buildOkSub}</p>
                      </div>
                      <CheckCircle2 size={20} className="apk-ready-check" />
                    </motion.div>
                  )}
                </div>

                <div className="exec-terminal__footer">
                  <span className="mono-label">{b.buildCmdLabel}</span>
                  <button
                    type="button"
                    className="btn btn--primary btn--sm"
                    onClick={buildState === 'done' ? startBuild : startBuild}
                    disabled={buildState === 'running'}
                  >
                    {buildState === 'running' ? (
                      <>
                        <span className="mini-spinner mini-spinner--light" /> {b.building}
                      </>
                    ) : buildState === 'done' ? (
                      <>
                        <RotateCcw size={14} /> {b.resetBuild}
                      </>
                    ) : (
                      <>
                        <Play size={14} /> {b.runBuild}
                      </>
                    )}
                  </button>
                </div>
              </div>
            </div>
          </div>
        </Reveal>

        <div className="build-bottom-grid">
          <Reveal className="build-mini-card-wrap">
            <SpotlightCard className="build-mini-card">
              <span className="build-mini-icon"><FileCode2 size={20} /></span>
              <h3>{b.wrapperTitle}</h3>
              <p>{b.noOverwrite}</p>
              <div className="wrapper-files mono-label">
                <span>gradlew</span>
                <span>gradlew.bat</span>
                <span>gradle-wrapper.jar</span>
              </div>
            </SpotlightCard>
          </Reveal>

          <Reveal className="build-mini-card-wrap" delay={0.06}>
            <SpotlightCard className="build-mini-card">
              <span className="build-mini-icon"><ShieldCheck size={20} /></span>
              <h3>{b.sandboxCardTitle}</h3>
              <div className="sandbox-bullets">
                {b.sandboxItems.map((item) => (
                  <div key={item.title}>
                    <strong>{item.title}</strong>
                    <p>{item.desc}</p>
                  </div>
                ))}
              </div>
            </SpotlightCard>
          </Reveal>

          <Reveal className="build-mini-card-wrap" delay={0.12}>
            <SpotlightCard className="build-mini-card">
              <span className="build-mini-icon"><Lock size={20} /></span>
              <h3>{b.guardTitle}</h3>
              <div className="segmented-tabs guard-seg">
                {b.guardModes.map((m, idx) => (
                  <button
                    type="button"
                    key={m.name}
                    className={guardIdx === idx ? 'is-active' : ''}
                    onClick={() => setGuardIdx(idx)}
                  >
                    {m.name}
                  </button>
                ))}
              </div>
              <div className="guard-sim-box">
                <div className="guard-policy-line mono-label">
                  <code>file.write("/sdcard/...")</code>
                  <span className={`guard-policy-badge guard-policy-badge--${guardIdx}`}>
                    {b.guardModes[guardIdx]?.name}
                  </span>
                </div>
                <p>{b.guardModes[guardIdx]?.desc}</p>
              </div>
              <div className="plan-mode-note">
                <ShieldAlert size={14} />
                <span>{b.planMode}</span>
              </div>
              <div className="guard-check-row"><Check size={12} /> AES-256-GCM Vault</div>
            </SpotlightCard>
          </Reveal>
        </div>
      </div>
    </section>
  );
};
