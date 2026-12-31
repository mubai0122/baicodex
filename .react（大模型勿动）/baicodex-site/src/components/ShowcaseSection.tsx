import React, { useState } from 'react';
import { AnimatePresence, motion } from 'motion/react';
import { Check, Layers, Moon, Palette, Sparkles, Sun } from 'lucide-react';
import { useI18n } from '../i18n';
import { ThemeMode } from '../types';
import { Reveal, SectionHeading } from './ui/MotionPrimitives';
import { assetUrl } from '../utils/assets';

export const ShowcaseSection: React.FC<{ theme: ThemeMode }> = ({ theme }) => {
  const { t } = useI18n();
  const s = t.showcase;
  const [mode, setMode] = useState<'dark' | 'light'>(theme === 'light' ? 'light' : 'dark');

  return (
    <section className="section showcase-section">
      <div className="container">
        <SectionHeading eyebrow={s.eyebrow} title={s.title} desc={s.desc} align="center" />

        <Reveal className={`showcase-board showcase-board--${mode}`}>
          <div className="showcase-board__top">
            <div className="segmented-tabs showcase-tabs">
              <button
                type="button"
                className={mode === 'dark' ? 'is-active' : ''}
                onClick={() => setMode('dark')}
              >
                <Moon size={14} /> {s.darkTab}
              </button>
              <button
                type="button"
                className={mode === 'light' ? 'is-active' : ''}
                onClick={() => setMode('light')}
              >
                <Sun size={14} /> {s.lightTab}
              </button>
            </div>
            <span className="showcase-official"><Sparkles size={13} /> {s.official}</span>
          </div>

          <div className="showcase-board__grid">
            <div className="showcase-phones">
              <div className="showcase-aurora" aria-hidden="true" />
              <AnimatePresence mode="wait">
                <motion.div
                  key={mode}
                  className="showcase-phones__pair"
                  initial={{ opacity: 0, y: 20, rotateX: 10 }}
                  animate={{ opacity: 1, y: 0, rotateX: 0 }}
                  exit={{ opacity: 0, y: -16 }}
                  transition={{ duration: 0.38 }}
                >
                  {[1, 2].map((n, idx) => (
                    <motion.div
                      key={n}
                      className={`showcase-mini-phone ${idx === 1 ? 'showcase-mini-phone--offset' : ''}`}
                      whileHover={{ y: -10, rotate: idx === 0 ? -2 : 2, scale: 1.03 }}
                      transition={{ type: 'spring', stiffness: 260, damping: 22 }}
                    >
                      <div className="showcase-mini-phone__speaker" />
                      <img
                        src={assetUrl(`screen-${mode}-${n}.png`)}
                        alt={`${mode === 'dark' ? s.darkTab : s.lightTab} ${n}`}
                        width={336}
                        height={730}
                        loading="lazy"
                        decoding="async"
                      />
                    </motion.div>
                  ))}
                </motion.div>
              </AnimatePresence>
              <p className="showcase-caption">{mode === 'dark' ? s.darkCaption : s.lightCaption}</p>
            </div>

            <div className="showcase-features">
              {s.features.map((f, i) => (
                <div className="showcase-feature" key={f.title}>
                  <span className="showcase-feature__icon">
                    {i === 0 ? <Palette size={18} /> : i === 1 ? <Layers size={18} /> : <Check size={18} />}
                  </span>
                  <div>
                    <h4>{f.title}</h4>
                    <p>{f.desc}</p>
                  </div>
                </div>
              ))}
            </div>
          </div>
        </Reveal>
      </div>
    </section>
  );
};
