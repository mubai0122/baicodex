import React, { useEffect, useRef, useState } from 'react';
import { AnimatePresence, motion, useScroll, useSpring } from 'motion/react';
import {
  Check,
  ChevronDown,
  Download,
  ExternalLink,
  Github,
  Languages,
  Menu,
  Moon,
  Palette,
  Sun,
  X,
} from 'lucide-react';
import { useI18n, LOCALES, Locale } from '../i18n';
import { ACCENTS, AccentId, ThemeMode } from '../types';
import { LogoMark } from './ui/LogoMark';

interface NavbarProps {
  theme: ThemeMode;
  onToggleTheme: () => void;
  accent: AccentId;
  onAccent: (a: AccentId) => void;
  stars: number;
}

export const Navbar: React.FC<NavbarProps> = ({ theme, onToggleTheme, accent, onAccent, stars }) => {
  const { t, locale, setLocale } = useI18n();
  const [scrolled, setScrolled] = useState(false);
  const [mobileOpen, setMobileOpen] = useState(false);
  const [langOpen, setLangOpen] = useState(false);
  const [accentOpen, setAccentOpen] = useState(false);
  const navRef = useRef<HTMLElement>(null);
  const { scrollYProgress } = useScroll();
  const progress = useSpring(scrollYProgress, { stiffness: 160, damping: 26, restDelta: 0.001 });

  useEffect(() => {
    const onScroll = () => setScrolled(window.scrollY > 20);
    onScroll();
    window.addEventListener('scroll', onScroll, { passive: true });
    return () => window.removeEventListener('scroll', onScroll);
  }, []);

  useEffect(() => {
    const onDown = (e: PointerEvent) => {
      if (navRef.current && !navRef.current.contains(e.target as Node)) {
        setLangOpen(false);
        setAccentOpen(false);
      }
    };
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        setLangOpen(false);
        setAccentOpen(false);
        setMobileOpen(false);
      }
    };
    document.addEventListener('pointerdown', onDown);
    document.addEventListener('keydown', onKey);
    return () => {
      document.removeEventListener('pointerdown', onDown);
      document.removeEventListener('keydown', onKey);
    };
  }, []);

  const links = [
    { href: '#features', label: t.nav.features },
    { href: '#marathon', label: t.nav.marathon },
    { href: '#build', label: t.nav.build },
    { href: '#capabilities', label: t.nav.capabilities },
    { href: '#stats', label: t.nav.stats },
  ];

  const currentLocale = LOCALES.find((l) => l.id === locale) || LOCALES[0];

  return (
    <>
      <motion.div className="scroll-progress" style={{ scaleX: progress }} aria-hidden="true" />
      <header ref={navRef} className={`site-header ${scrolled ? 'is-scrolled' : ''}`}>
        <div className="container nav-inner">
          <a href="#top" className="brand" aria-label="Baicodex Home">
            <LogoMark size={38} />
            <span className="brand__text">
              <span className="brand__name">Baicodex</span>
              <span className="brand__sub">ANDROID AGENT</span>
            </span>
          </a>

          <nav className="desktop-nav" aria-label="Primary">
            {links.map((l) => (
              <a key={l.href} href={l.href} className="nav-link">
                {l.label}
              </a>
            ))}
          </nav>

          <div className="nav-actions">
            {/* Accent picker */}
            <div className="popover-wrap">
              <button
                type="button"
                className={`icon-btn ${accentOpen ? 'is-active' : ''}`}
                aria-label={t.ui.accent}
                title={t.ui.accent}
                aria-expanded={accentOpen}
                onClick={() => {
                  setAccentOpen((v) => !v);
                  setLangOpen(false);
                }}
              >
                <Palette size={18} />
                <span className="icon-btn__swatch-dot" />
              </button>
              <AnimatePresence>
                {accentOpen && (
                  <motion.div
                    className="popover accent-popover"
                    initial={{ opacity: 0, y: 8, scale: 0.96 }}
                    animate={{ opacity: 1, y: 0, scale: 1 }}
                    exit={{ opacity: 0, y: 6, scale: 0.97 }}
                    transition={{ duration: 0.18 }}
                  >
                    <div className="popover__title">{t.ui.accent}</div>
                    <div className="accent-grid">
                      {ACCENTS.map((a) => (
                        <button
                          type="button"
                          key={a.id}
                          className={`accent-option ${accent === a.id ? 'is-selected' : ''}`}
                          onClick={() => {
                            onAccent(a.id);
                            setAccentOpen(false);
                          }}
                        >
                          <span
                            className="accent-option__swatch"
                            style={{ background: `linear-gradient(135deg, ${a.primary}, ${a.secondary})` }}
                          >
                            {accent === a.id && <Check size={13} color="#fff" strokeWidth={3} />}
                          </span>
                          <span>{a.names[locale]}</span>
                        </button>
                      ))}
                    </div>
                  </motion.div>
                )}
              </AnimatePresence>
            </div>

            {/* Theme switch */}
            <button
              type="button"
              className="icon-btn"
              onClick={onToggleTheme}
              aria-label={theme === 'dark' ? t.ui.themeToLight : t.ui.themeToDark}
              title={theme === 'dark' ? t.ui.themeToLight : t.ui.themeToDark}
            >
              <AnimatePresence mode="wait" initial={false}>
                <motion.span
                  key={theme}
                  initial={{ rotate: -90, opacity: 0, scale: 0.5 }}
                  animate={{ rotate: 0, opacity: 1, scale: 1 }}
                  exit={{ rotate: 90, opacity: 0, scale: 0.5 }}
                  transition={{ duration: 0.24 }}
                  style={{ display: 'inline-flex' }}
                >
                  {theme === 'dark' ? <Sun size={18} /> : <Moon size={18} />}
                </motion.span>
              </AnimatePresence>
            </button>

            {/* Language dropdown */}
            <div className="popover-wrap">
              <button
                type="button"
                className={`lang-btn ${langOpen ? 'is-active' : ''}`}
                onClick={() => {
                  setLangOpen((v) => !v);
                  setAccentOpen(false);
                }}
                aria-expanded={langOpen}
                aria-label={t.ui.language}
              >
                <Languages size={16} />
                <span className="lang-btn__label">{currentLocale.short}</span>
                <ChevronDown size={13} className={langOpen ? 'rotate-180' : ''} />
              </button>
              <AnimatePresence>
                {langOpen && (
                  <motion.div
                    className="popover lang-popover"
                    initial={{ opacity: 0, y: 8, scale: 0.96 }}
                    animate={{ opacity: 1, y: 0, scale: 1 }}
                    exit={{ opacity: 0, y: 6, scale: 0.97 }}
                    transition={{ duration: 0.18 }}
                  >
                    <div className="popover__title">{t.ui.language}</div>
                    {LOCALES.map((l) => (
                      <button
                        type="button"
                        key={l.id}
                        className={`lang-option ${locale === l.id ? 'is-selected' : ''}`}
                        onClick={() => {
                          setLocale(l.id as Locale);
                          setLangOpen(false);
                        }}
                      >
                        <span>{l.label}</span>
                        {locale === l.id && <Check size={15} />}
                      </button>
                    ))}
                  </motion.div>
                )}
              </AnimatePresence>
            </div>

            <a
              href="https://github.com/mubai0122/baicodex"
              target="_blank"
              rel="noreferrer"
              className="btn btn--ghost btn--sm nav-github"
              title={t.nav.github}
            >
              <Github size={16} />
              <span className="nav-github__stars">{stars}</span>
            </a>

            <a href="#download" className="btn btn--primary btn--sm nav-download">
              <Download size={15} />
              <span>{t.nav.download}</span>
            </a>

            <button
              type="button"
              className="icon-btn mobile-menu-btn"
              onClick={() => setMobileOpen((v) => !v)}
              aria-label={mobileOpen ? t.nav.closeMenu : t.nav.openMenu}
              aria-expanded={mobileOpen}
            >
              {mobileOpen ? <X size={20} /> : <Menu size={20} />}
            </button>
          </div>
        </div>

        <AnimatePresence>
          {mobileOpen && (
            <motion.div
              className="mobile-drawer"
              initial={{ opacity: 0, height: 0 }}
              animate={{ opacity: 1, height: 'auto' }}
              exit={{ opacity: 0, height: 0 }}
              transition={{ duration: 0.28, ease: [0.22, 1, 0.36, 1] }}
            >
              <div className="container mobile-drawer__inner">
                <div className="mobile-links">
                  {links.map((l) => (
                    <a key={l.href} href={l.href} onClick={() => setMobileOpen(false)}>
                      {l.label}
                    </a>
                  ))}
                  <a href="https://agent.ai.baiccb.cn/docs/" target="_blank" rel="noreferrer">
                    {t.nav.docs} <ExternalLink size={14} />
                  </a>
                </div>
                <div className="mobile-controls">
                  <div className="mobile-langs">
                    {LOCALES.map((l) => (
                      <button
                        type="button"
                        key={l.id}
                        className={locale === l.id ? 'is-active' : ''}
                        onClick={() => setLocale(l.id)}
                      >
                        {l.label}
                      </button>
                    ))}
                  </div>
                  <div className="mobile-accents">
                    {ACCENTS.map((a) => (
                      <button
                        type="button"
                        key={a.id}
                        className={`mobile-swatch ${accent === a.id ? 'is-active' : ''}`}
                        style={{ background: `linear-gradient(135deg, ${a.primary}, ${a.secondary})` }}
                        aria-label={a.names[locale]}
                        onClick={() => onAccent(a.id)}
                      />
                    ))}
                  </div>
                </div>
              </div>
            </motion.div>
          )}
        </AnimatePresence>
      </header>
    </>
  );
};
