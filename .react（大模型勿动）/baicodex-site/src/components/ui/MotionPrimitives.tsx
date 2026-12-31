import React, { useRef } from 'react';
import { motion, useMotionValue, useReducedMotion, useSpring } from 'motion/react';

export const Reveal: React.FC<{
  children: React.ReactNode;
  className?: string;
  delay?: number;
  y?: number;
}> = ({ children, className = '', delay = 0, y = 26 }) => {
  const reduce = useReducedMotion();
  return (
    <motion.div
      className={className}
      initial={reduce ? { opacity: 0 } : { opacity: 0, y, filter: 'blur(8px)' }}
      whileInView={reduce ? { opacity: 1 } : { opacity: 1, y: 0, filter: 'blur(0px)' }}
      viewport={{ once: true, margin: '-50px' }}
      transition={{ duration: 0.68, delay, ease: [0.22, 1, 0.36, 1] }}
    >
      {children}
    </motion.div>
  );
};

export const SpotlightCard: React.FC<{
  children: React.ReactNode;
  className?: string;
  style?: React.CSSProperties;
  onClick?: () => void;
}> = ({ children, className = '', style, onClick }) => {
  const ref = useRef<HTMLDivElement>(null);
  const handleMove = (e: React.PointerEvent<HTMLDivElement>) => {
    const el = ref.current;
    if (!el) return;
    const r = el.getBoundingClientRect();
    el.style.setProperty('--mx', `${e.clientX - r.left}px`);
    el.style.setProperty('--my', `${e.clientY - r.top}px`);
  };
  return (
    <div
      ref={ref}
      className={`spotlight-card ${className}`}
      style={style}
      onPointerMove={handleMove}
      onClick={onClick}
    >
      <div className="spotlight-card__glow" aria-hidden="true" />
      <div className="spotlight-card__content">{children}</div>
    </div>
  );
};

export const Magnetic: React.FC<{ children: React.ReactNode; strength?: number; className?: string }> = ({
  children,
  strength = 0.18,
  className = '',
}) => {
  const ref = useRef<HTMLDivElement>(null);
  const x = useMotionValue(0);
  const y = useMotionValue(0);
  const sx = useSpring(x, { stiffness: 260, damping: 18, mass: 0.4 });
  const sy = useSpring(y, { stiffness: 260, damping: 18, mass: 0.4 });
  const reduce = useReducedMotion();

  return (
    <motion.div
      ref={ref}
      className={`magnetic-wrap ${className}`}
      style={{ x: reduce ? 0 : sx, y: reduce ? 0 : sy }}
      onPointerMove={(e) => {
        if (reduce || !ref.current) return;
        const r = ref.current.getBoundingClientRect();
        x.set((e.clientX - (r.left + r.width / 2)) * strength);
        y.set((e.clientY - (r.top + r.height / 2)) * strength);
      }}
      onPointerLeave={() => {
        x.set(0);
        y.set(0);
      }}
    >
      {children}
    </motion.div>
  );
};

export const Marquee: React.FC<{ items: string[]; duration?: number }> = ({ items, duration = 42 }) => {
  const doubled = [...items, ...items];
  return (
    <div className="marquee" aria-label={items.join(', ')}>
      <div className="marquee__track" style={{ ['--marquee-duration' as string]: `${duration}s` }}>
        {doubled.map((item, idx) => (
          <span className="marquee__item" key={`${item}-${idx}`} aria-hidden={idx >= items.length}>
            <span className="marquee__diamond" />
            {item}
          </span>
        ))}
      </div>
    </div>
  );
};

export const SectionHeading: React.FC<{
  eyebrow: string;
  title: string;
  accent?: string;
  desc?: string;
  align?: 'left' | 'center';
  extra?: React.ReactNode;
}> = ({ eyebrow, title, accent, desc, align = 'left', extra }) => (
  <Reveal className={`section-heading section-heading--${align}`}>
    <div className="eyebrow-pill">
      <span className="eyebrow-pill__dot" />
      {eyebrow}
    </div>
    <h2 className="section-title">
      {title}{' '}
      {accent && <span className="text-gradient">{accent}</span>}
    </h2>
    {desc && <p className="section-desc">{desc}</p>}
    {extra}
  </Reveal>
);
