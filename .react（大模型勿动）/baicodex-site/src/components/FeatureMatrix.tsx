import React, { useMemo, useState } from 'react';
import { AnimatePresence, motion } from 'motion/react';
import {
  Bot,
  Boxes,
  Braces,
  Cpu,
  DatabaseBackup,
  EyeOff,
  Gauge,
  GitBranch,
  Globe,
  HousePlug,
  KeyRound,
  Languages,
  MessageSquareCode,
  Mic,
  Music,
  Network,
  Palette,
  Puzzle,
  ScanLine,
  Search,
  ShieldCheck,
  SmartphoneNfc,
  Sparkles,
  SquareTerminal,
  Users,
  Wrench,
  Presentation,
  X,
  LucideIcon,
} from 'lucide-react';
import { useI18n, fmt } from '../i18n';
import { SectionHeading } from './ui/MotionPrimitives';

const ICON_MAP: Record<string, LucideIcon> = {
  MessageSquareCode,
  Gauge,
  Users,
  Mic,
  GitBranch,
  ScanTouch: ScanLine,
  Globe,
  Braces,
  TerminalSquare: SquareTerminal,
  Puzzle,
  Wrench,
  ShieldCheck,
  Boxes,
  Sparkles,
  Presentation,
  Cpu,
  HousePlug,
  Music,
  Network,
  SmartphoneNfc,
  Bot,
  KeyRound,
  EyeOff,
  DatabaseBackup,
  Palette,
  Layers: Boxes,
  Languages,
};

export const FeatureMatrix: React.FC = () => {
  const { t } = useI18n();
  const m = t.matrix;
  const [cat, setCat] = useState('all');
  const [query, setQuery] = useState('');

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    return m.items.filter((item) => {
      const matchCat = cat === 'all' || item.cat === cat;
      const matchQ =
        !q ||
        item.title.toLowerCase().includes(q) ||
        item.desc.toLowerCase().includes(q) ||
        item.tags.some((tag) => tag.toLowerCase().includes(q));
      return matchCat && matchQ;
    });
  }, [m.items, cat, query]);

  return (
    <section id="capabilities" className="section matrix-section">
      <div className="container">
        <SectionHeading
          eyebrow={m.eyebrow}
          title={m.title}
          desc={m.desc}
          align="center"
        />

        <div className="matrix-toolbar">
          <div className="matrix-cats" role="tablist" aria-label={m.eyebrow}>
            {m.categories.map((c) => (
              <button
                type="button"
                role="tab"
                aria-selected={cat === c.id}
                key={c.id}
                className={`matrix-cat ${cat === c.id ? 'is-active' : ''}`}
                onClick={() => setCat(c.id)}
              >
                {cat === c.id && (
                  <motion.span
                    layoutId="matrixCatBg"
                    className="matrix-cat__bg"
                    transition={{ type: 'spring', stiffness: 380, damping: 30 }}
                  />
                )}
                <span className="matrix-cat__label">{c.label}</span>
              </button>
            ))}
          </div>

          <div className="matrix-search">
            <Search size={16} />
            <input
              type="search"
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              placeholder={m.searchPlaceholder}
              aria-label={m.searchPlaceholder}
            />
            {query && (
              <button type="button" onClick={() => setQuery('')} aria-label={m.clear}>
                <X size={14} />
              </button>
            )}
          </div>
        </div>

        <div className="matrix-count mono-label">
          {fmt(m.resultText, { shown: filtered.length, total: m.items.length })}
        </div>

        <motion.div layout className="matrix-grid">
          <AnimatePresence mode="popLayout">
            {filtered.map((item) => {
              const Icon = ICON_MAP[item.icon] || Boxes;
              return (
                <motion.article
                  layout
                  key={item.title}
                  className="feature-tile"
                  initial={{ opacity: 0, scale: 0.94, y: 16 }}
                  animate={{ opacity: 1, scale: 1, y: 0 }}
                  exit={{ opacity: 0, scale: 0.94 }}
                  transition={{ duration: 0.28 }}
                  whileHover={{ y: -5 }}
                >
                  <div className="feature-tile__top">
                    <span className="feature-tile__icon"><Icon size={19} /></span>
                    {item.experimental && (
                      <span className="experimental-badge">{t.sectionCommon.experimental}</span>
                    )}
                  </div>
                  <h3>{item.title}</h3>
                  <p>{item.desc}</p>
                  <div className="feature-tile__tags">
                    {item.tags.map((tag) => (
                      <span key={tag}>{tag}</span>
                    ))}
                  </div>
                </motion.article>
              );
            })}
          </AnimatePresence>
        </motion.div>

        {filtered.length === 0 && (
          <div className="matrix-empty">
            <p>{m.noResult}</p>
            <button type="button" className="btn btn--glass btn--sm" onClick={() => { setQuery(''); setCat('all'); }}>
              {m.clear}
            </button>
          </div>
        )}
      </div>
    </section>
  );
};
