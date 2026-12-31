import React, { useEffect, useRef, useState } from 'react';
import { motion, useMotionValue, useSpring, useTransform } from 'motion/react';
import { ArrowRight, ArrowUpRight, Box, Check, Download, Github, PlayCircle, ShieldCheck, Sparkles } from 'lucide-react';
import NumberFlow from '@number-flow/react';
import { useI18n, fmt } from '../i18n';
import { AccentId, ThemeMode } from '../types';
import { LogoMark } from './ui/LogoMark';
import { Magnetic, Marquee } from './ui/MotionPrimitives';
import { TaskPhone } from './TaskPhone';
import { ReleasesState } from '../services/api';
import { pickArchAsset } from '../services/api';

interface HeroProps {
  theme: ThemeMode;
  accent: AccentId;
  releases: ReleasesState;
}

export const Hero: React.FC<HeroProps> = ({ theme, accent, releases }) => {
  const { t, tag } = useI18n();
  const [mounted, setMounted] = useState(false);
  const stageRef = useRef<HTMLDivElement>(null);

  const mx = useMotionValue(0);
  const my = useMotionValue(0);
  const rotateY = useSpring(useTransform(mx, [-0.5, 0.5], [-7, 7]), { stiffness: 140, damping: 20 });
  const rotateX = useSpring(useTransform(my, [-0.5, 0.5], [6, -6]), { stiffness: 140, damping: 20 });

  useEffect(() => {
    const id = requestAnimationFrame(() => setMounted(true));
    return () => cancelAnimationFrame(id);
  }, []);

  const stableRelease =
    releases.items.find((r) => !r.prerelease) || releases.items[0];
  const tagName = stableRelease?.tagName || 'v4.5.0';
  const v8a = stableRelease ? pickArchAsset(stableRelease.assets, 'v8a') : undefined;
  const apkUrl =
    v8a?.browser_download_url ||
    'https://github.com/mubai0122/baicodex/releases/download/v4.5.0/BaicodexV4.5.0-v8a.apk';

  return (
    <>
      <section id="top" className="hero">
        <div className="hero-bg" aria-hidden="true">
          <div className="hero-aurora hero-aurora--1" />
          <div className="hero-aurora hero-aurora--2" />
          <div className="hero-grid" />
          <div className="hero-beam" />
        </div>

        <div className="container hero-inner">
          <div className="hero-copy">
            <motion.a
              href="#download"
              className="release-pill"
              initial={{ opacity: 0, y: 14 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ duration: 0.55 }}
            >
              <span className="release-pill__tag">
                <Sparkles size={11} /> NEW
              </span>
              <span className="release-pill__text">{t.hero.pill}</span>
              <ArrowRight size={14} />
            </motion.a>

            <motion.div
              className="hero-eyebrow mono-label"
              initial={{ opacity: 0 }}
              animate={{ opacity: 1 }}
              transition={{ delay: 0.1, duration: 0.6 }}
            >
              {t.hero.eyebrow}
            </motion.div>

            <motion.h1
              className="hero-title"
              initial={{ opacity: 0, y: 26, filter: 'blur(10px)' }}
              animate={{ opacity: 1, y: 0, filter: 'blur(0px)' }}
              transition={{ delay: 0.14, duration: 0.75, ease: [0.22, 1, 0.36, 1] }}
            >
              <span>{t.hero.titleLine1}</span>
              <span>
                {t.hero.titleLine2}
                <em className="text-gradient">{t.hero.titleAccent}</em>
              </span>
            </motion.h1>

            <motion.p
              className="hero-desc"
              initial={{ opacity: 0, y: 18 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ delay: 0.26, duration: 0.65 }}
            >
              {t.hero.desc}
            </motion.p>

            <motion.div
              className="hero-ctas"
              initial={{ opacity: 0, y: 18 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ delay: 0.34, duration: 0.65 }}
            >
              <Magnetic strength={0.14}>
                <a href={apkUrl} className="btn btn--primary btn--lg hero-primary-btn" target="_blank" rel="noreferrer">
                  <Download size={19} />
                  <span className="hero-primary-btn__text">
                    <strong>{t.hero.downloadBtn}</strong>
                    <small>{fmt(t.hero.downloadSub, { version: tagName })}</small>
                  </span>
                </a>
              </Magnetic>
              <Magnetic strength={0.14}>
                <a
                  href="https://github.com/mubai0122/baicodex"
                  target="_blank"
                  rel="noreferrer"
                  className="btn btn--glass btn--lg"
                >
                  <Github size={19} />
                  <span>{t.hero.githubBtn}</span>
                  <ArrowUpRight size={15} className="btn-arrow" />
                </a>
              </Magnetic>
              <a href="https://agent.ai.baiccb.cn/docs/" target="_blank" rel="noreferrer" className="hero-doc-link">
                <PlayCircle size={16} /> {t.hero.docsBtn}
              </a>
            </motion.div>

            <motion.div
              className="hero-trust"
              initial={{ opacity: 0 }}
              animate={{ opacity: 1 }}
              transition={{ delay: 0.45, duration: 0.7 }}
            >
              {t.hero.trust.map((item) => (
                <span key={item}>
                  <Check size={13} strokeWidth={2.6} /> {item}
                </span>
              ))}
            </motion.div>
          </div>

          <motion.div
            ref={stageRef}
            className="hero-stage"
            style={{ rotateX, rotateY, transformPerspective: 1300 }}
            onPointerMove={(e) => {
              const r = stageRef.current?.getBoundingClientRect();
              if (!r) return;
              mx.set((e.clientX - r.left) / r.width - 0.5);
              my.set((e.clientY - r.top) / r.height - 0.5);
            }}
            onPointerLeave={() => {
              mx.set(0);
              my.set(0);
            }}
            initial={{ opacity: 0, scale: 0.94, y: 30 }}
            animate={{ opacity: 1, scale: 1, y: 0 }}
            transition={{ delay: 0.2, duration: 0.9, ease: [0.22, 1, 0.36, 1] }}
          >
            <div className="orbit-system" aria-hidden="true">
              <div className="orbit-ring orbit-ring--1" />
              <div className="orbit-ring orbit-ring--2" />
              <div className="orbit-ring orbit-ring--3" />
              <div className="orbit-glow" />
              <svg className="orbit-svg" viewBox="0 0 560 560">
                <defs>
                  <linearGradient id="orbitGrad" x1="0" y1="0" x2="1" y2="1">
                    <stop offset="0%" stopColor="var(--accent)" stopOpacity="0" />
                    <stop offset="45%" stopColor="var(--accent)" stopOpacity="0.55" />
                    <stop offset="100%" stopColor="var(--accent-2)" stopOpacity="0" />
                  </linearGradient>
                </defs>
                <path
                  d="M 40 390 C 140 120, 420 80, 520 260 S 380 510, 140 460"
                  fill="none"
                  stroke="url(#orbitGrad)"
                  strokeWidth="1.5"
                  className="orbit-dash-path"
                />
              </svg>
            </div>

            <div className="stage-top-label mono-label">
              <span className="pulse-dot" /> {t.hero.stageLabel}
            </div>

            <div className="float-chip float-chip--model">
              <span className="float-chip__icon"><Box size={16} /></span>
              <div>
                <strong>{t.hero.floatModel}</strong>
                <small>{t.hero.floatBuild}</small>
              </div>
            </div>

            <div className="float-chip float-chip--shield">
              <span className="float-chip__icon"><ShieldCheck size={16} /></span>
              <div>
                <strong>{t.hero.floatPriv}</strong>
                <small>Keystore · Vault</small>
              </div>
            </div>

            <div className="float-chip float-chip--perm">
              <LogoMark size={24} glow={false} />
              <div>
                <strong>{t.hero.floatRoot}</strong>
                <small>{t.hero.compareCodex}</small>
              </div>
            </div>

            <TaskPhone theme={theme} accent={accent} />
          </motion.div>
        </div>

        <div className="container">
          <motion.div
            className="hero-stats-bar"
            initial={{ opacity: 0, y: 24 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ delay: 0.5, duration: 0.7 }}
          >
            <div className="hero-stats-grid">
              {t.hero.stats.map((s, idx) => (
                <div className="hero-stat" key={idx}>
                  <div className="hero-stat__value">
                    <NumberFlow
                      value={mounted ? s.value : 0}
                      locales={tag}
                      format={{
                        minimumFractionDigits: s.decimals,
                        maximumFractionDigits: s.decimals,
                      }}
                    />
                    <span className="hero-stat__suffix">{s.suffix}</span>
                  </div>
                  <div className="hero-stat__label">{s.label}</div>
                </div>
              ))}
            </div>
            <p className="hero-compare-note">{t.hero.compareNote}</p>
          </motion.div>
        </div>
      </section>

      <div className="tech-ribbon">
        <Marquee items={t.marquee} duration={48} />
      </div>
    </>
  );
};
