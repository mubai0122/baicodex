import React, { useEffect, useState } from 'react';
import { AnimatePresence, motion } from 'motion/react';
import { ArrowUp, ArrowUpRight, ChevronDown, Download, Github, Sparkles } from 'lucide-react';
import { useI18n } from '../i18n';
import { LogoMark } from './ui/LogoMark';
import { Magnetic, Reveal } from './ui/MotionPrimitives';

export const ClosingSections: React.FC = () => {
  const { t } = useI18n();
  const [openIdx, setOpenIdx] = useState<number | null>(0);
  const [showTop, setShowTop] = useState(false);

  useEffect(() => {
    const onScroll = () => setShowTop(window.scrollY > 700);
    window.addEventListener('scroll', onScroll, { passive: true });
    return () => window.removeEventListener('scroll', onScroll);
  }, []);

  return (
    <>
      <section className="section faq-section">
        <div className="container faq-container">
          <div className="faq-header">
            <span className="eyebrow-pill"><span className="eyebrow-pill__dot" />{t.faq.eyebrow}</span>
            <h2 className="section-title">{t.faq.title}</h2>
            <p className="section-desc">{t.faq.desc}</p>
          </div>

          <div className="faq-list">
            {t.faq.items.map((item, idx) => {
              const open = openIdx === idx;
              return (
                <Reveal key={item.q} delay={idx * 0.04} className="faq-item-wrap">
                  <div className={`faq-item ${open ? 'is-open' : ''}`}>
                    <button
                      type="button"
                      className="faq-question"
                      onClick={() => setOpenIdx(open ? null : idx)}
                      aria-expanded={open}
                    >
                      <span>{item.q}</span>
                      <ChevronDown size={18} className={open ? 'rotate-180' : ''} />
                    </button>
                    <AnimatePresence initial={false}>
                      {open && (
                        <motion.div
                          className="faq-answer"
                          initial={{ height: 0, opacity: 0 }}
                          animate={{ height: 'auto', opacity: 1 }}
                          exit={{ height: 0, opacity: 0 }}
                          transition={{ duration: 0.28, ease: [0.22, 1, 0.36, 1] }}
                        >
                          <p>{item.a}</p>
                        </motion.div>
                      )}
                    </AnimatePresence>
                  </div>
                </Reveal>
              );
            })}
          </div>
        </div>
      </section>

      <section className="final-cta-section">
        <div className="container">
          <Reveal className="final-cta-card">
            <div className="final-cta-halo" aria-hidden="true">
              <i /><i /><i />
            </div>
            <div className="final-cta-content">
              <div className="final-cta-logo">
                <LogoMark size={72} />
              </div>
              <div className="eyebrow-pill eyebrow-pill--dark">
                <Sparkles size={12} /> {t.cta.eyebrow}
              </div>
              <h2>
                {t.cta.title}
                <span className="text-gradient">{t.cta.titleAccent}</span>
              </h2>
              <p>{t.cta.desc}</p>
              <div className="final-cta-btns">
                <Magnetic strength={0.14}>
                  <a href="#download" className="btn btn--primary btn--lg">
                    <Download size={19} /> {t.cta.primary}
                  </a>
                </Magnetic>
                <Magnetic strength={0.14}>
                  <a
                    href="https://github.com/mubai0122/baicodex"
                    target="_blank"
                    rel="noreferrer"
                    className="btn btn--glass-dark btn--lg"
                  >
                    <Github size={19} /> {t.cta.secondary} <ArrowUpRight size={15} />
                  </a>
                </Magnetic>
              </div>
              <span className="final-cta-note mono-label">{t.cta.note}</span>
            </div>
          </Reveal>
        </div>
      </section>

      <footer className="site-footer">
        <div className="container">
          <div className="footer-top">
            <div className="footer-brand">
              <div className="footer-brand__logo">
                <LogoMark size={42} />
                <div>
                  <strong>Baicodex</strong>
                  <span className="mono-label">ANDROID AGENT</span>
                </div>
              </div>
              <p>{t.footer.tagline}</p>
            </div>

            <div className="footer-groups">
              {t.footer.groups.map((g) => (
                <div className="footer-group" key={g.title}>
                  <h4>{g.title}</h4>
                  {g.links.map((l) => (
                    <a
                      key={l.href}
                      href={l.href}
                      target={l.href.startsWith('http') ? '_blank' : undefined}
                      rel={l.href.startsWith('http') ? 'noreferrer' : undefined}
                    >
                      {l.label}
                    </a>
                  ))}
                </div>
              ))}
            </div>
          </div>

          <div className="footer-bottom">
            <div>
              <p>{t.footer.copyright}</p>
              <small>{t.footer.licenseNote}</small>
            </div>
            <a href="#top" className="footer-top-link">
              {t.footer.top} <ArrowUp size={14} />
            </a>
          </div>
        </div>
      </footer>

      <AnimatePresence>
        {showTop && (
          <motion.a
            href="#top"
            className="back-to-top"
            aria-label={t.ui.backToTop}
            initial={{ opacity: 0, scale: 0.8, y: 12 }}
            animate={{ opacity: 1, scale: 1, y: 0 }}
            exit={{ opacity: 0, scale: 0.8, y: 12 }}
            whileHover={{ y: -3 }}
          >
            <ArrowUp size={18} />
          </motion.a>
        )}
      </AnimatePresence>
    </>
  );
};
