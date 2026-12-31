import React, { useEffect, useMemo, useRef, useState } from 'react';
import { motion } from 'motion/react';
import {
  Activity,
  ArrowUpRight,
  BarChart3,
  CalendarDays,
  Check,
  LineChart,
  Pin,
  Radio,
  RefreshCw,
  Smartphone,
  TrendingUp,
  Zap,
} from 'lucide-react';
import NumberFlow from '@number-flow/react';
import { useI18n, fmt } from '../i18n';
import { UsagePoint, UsageState } from '../services/api';
import { SectionHeading } from './ui/MotionPrimitives';
import { useToast } from './ui/Toast';

interface UsageStatsProps {
  usage: UsageState;
  refreshing: boolean;
  onRefresh: () => void;
}

type RangeKey = '7' | '14' | '30' | 'all';
type MetricKey = 'logins' | 'devices';

function smoothPath(pts: { x: number; y: number }[]): string {
  if (!pts.length) return '';
  if (pts.length === 1) return `M ${pts[0].x} ${pts[0].y}`;
  let d = `M ${pts[0].x.toFixed(2)} ${pts[0].y.toFixed(2)}`;
  for (let i = 0; i < pts.length - 1; i++) {
    const p0 = pts[i];
    const p1 = pts[i + 1];
    const dx = (p1.x - p0.x) * 0.36;
    d += ` C ${(p0.x + dx).toFixed(2)} ${p0.y.toFixed(2)}, ${(p1.x - dx).toFixed(2)} ${p1.y.toFixed(2)}, ${p1.x.toFixed(2)} ${p1.y.toFixed(2)}`;
  }
  return d;
}

function niceCeil(v: number): number {
  if (v <= 10) return 10;
  const mag = Math.pow(10, Math.floor(Math.log10(v)));
  const norm = v / mag;
  const nice = norm <= 1.2 ? 1.2 : norm <= 1.5 ? 1.5 : norm <= 2 ? 2 : norm <= 2.5 ? 2.5 : norm <= 3 ? 3 : norm <= 4 ? 4 : norm <= 5 ? 5 : norm <= 6 ? 6 : norm <= 8 ? 8 : 10;
  return nice * mag;
}

export const UsageStatsSection: React.FC<UsageStatsProps> = ({ usage, refreshing, onRefresh }) => {
  const { t, tag } = useI18n();
  const s = t.stats;
  const { push } = useToast();

  const [range, setRange] = useState<RangeKey>('30');
  const [metric, setMetric] = useState<MetricKey>('logins');
  const [mode, setMode] = useState<'curve' | 'bar'>('curve');
  const [showAvg, setShowAvg] = useState(true);
  const [activeIdx, setActiveIdx] = useState<number | null>(null);
  const [pinnedIdx, setPinnedIdx] = useState<number | null>(null);
  const [width, setWidth] = useState(900);
  const boxRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    const el = boxRef.current;
    if (!el) return;
    const ro = new ResizeObserver((entries) => {
      for (const entry of entries) setWidth(entry.contentRect.width);
    });
    ro.observe(el);
    return () => ro.disconnect();
  }, []);

  useEffect(() => {
    setPinnedIdx(null);
    setActiveIdx(null);
  }, [range, metric]);

  const sliced = useMemo(() => {
    const pts = usage.history.points || [];
    if (range === 'all') return pts;
    const n = Number(range);
    return pts.slice(Math.max(0, pts.length - n));
  }, [usage.history.points, range]);

  const { visible, skippedNull } = useMemo(() => {
    if (metric === 'devices') {
      const nonNull = sliced.filter((p) => p.deviceCount !== null && p.deviceCount !== undefined);
      return { visible: nonNull, skippedNull: sliced.length - nonNull.length };
    }
    return { visible: sliced, skippedNull: 0 };
  }, [sliced, metric]);

  const getValue = (p: UsagePoint) => (metric === 'logins' ? p.loginCount : Number(p.deviceCount || 0));

  const stats = useMemo(() => {
    const vals = visible.map(getValue);
    const sum = vals.reduce((a, b) => a + b, 0);
    const avg = vals.length ? sum / vals.length : 0;
    let peakI = 0;
    vals.forEach((v, i) => {
      if (v > vals[peakI]) peakI = i;
    });
    return { sum, avg, peak: vals[peakI] ?? 0, peakI };
  }, [visible, metric]);

  const rangeDeviceSum = useMemo(
    () => sliced.reduce((acc, p) => acc + (p.deviceCount || 0), 0),
    [sliced],
  );

  const height = width < 560 ? 270 : 330;
  const pad = { l: width < 560 ? 38 : 50, r: 20, t: 30, b: 38 };
  const plotW = Math.max(50, width - pad.l - pad.r);
  const plotH = height - pad.t - pad.b;
  const maxVal = niceCeil(Math.max(...visible.map(getValue), 1) * 1.12);
  const bottomY = pad.t + plotH;

  const coords = visible.map((p, i) => {
    const x =
      mode === 'bar'
        ? pad.l + ((i + 0.5) / Math.max(1, visible.length)) * plotW
        : pad.l + (visible.length <= 1 ? plotW / 2 : (i / (visible.length - 1)) * plotW);
    return { x, y: pad.t + plotH - (getValue(p) / maxVal) * plotH };
  });

  const lineD = smoothPath(coords);
  const areaD = coords.length
    ? `${lineD} L ${coords[coords.length - 1].x.toFixed(2)} ${bottomY} L ${coords[0].x.toFixed(2)} ${bottomY} Z`
    : '';

  const yTicks = [0, 1, 2, 3, 4].map((i) => {
    const v = (maxVal / 4) * i;
    return { v, y: bottomY - (i / 4) * plotH };
  });

  const xTickIndices = useMemo(() => {
    const n = visible.length;
    if (!n) return [];
    const maxTicks = width < 560 ? 4 : 8;
    if (n <= maxTicks) return visible.map((_, i) => i);
    const step = (n - 1) / (maxTicks - 1);
    const set = new Set<number>();
    for (let k = 0; k < maxTicks; k++) set.add(Math.round(k * step));
    return Array.from(set).sort((a, b) => a - b);
  }, [visible.length, width]);

  const shownIdx = pinnedIdx !== null ? pinnedIdx : activeIdx;
  const shownPoint = shownIdx !== null ? visible[shownIdx] : null;
  const shownCoord = shownIdx !== null ? coords[shownIdx] : null;

  const formatShortDate = (iso: string) => {
    const parts = iso.split('-');
    return parts.length === 3 ? `${parts[1]}-${parts[2]}` : iso;
  };

  const formatSyncTime = (iso: string) => {
    const d = new Date(iso);
    if (Number.isNaN(d.getTime())) return iso;
    return new Intl.DateTimeFormat(tag, { hour: '2-digit', minute: '2-digit', second: '2-digit', hour12: false }).format(d);
  };

  const nf = (n: number) => new Intl.NumberFormat(tag).format(Math.round(n));

  const resolveIndexFromClientX = (clientX: number) => {
    const svg = boxRef.current?.querySelector('svg.usage-chart-svg');
    if (!svg || !visible.length) return null;
    const r = svg.getBoundingClientRect();
    const scaleX = width / r.width;
    const localX = (clientX - r.left) * scaleX;
    if (localX < pad.l - 6 || localX > width - pad.r + 6) return null;
    const ratio = Math.max(0, Math.min(1, (localX - pad.l) / plotW));
    const idx =
      mode === 'bar'
        ? Math.floor(ratio * visible.length)
        : Math.round(ratio * Math.max(1, visible.length - 1));
    return Math.max(0, Math.min(visible.length - 1, idx));
  };

  const barSlot = visible.length ? plotW / visible.length : 0;
  const barW = Math.max(2, Math.min(34, barSlot * 0.62));

  return (
    <section id="stats" className="section stats-section">
      <div className="container">
        <SectionHeading
          eyebrow={s.eyebrow}
          title={s.title}
          desc={s.desc}
          extra={
            <div className="stats-sync-bar">
              <span className={`status-badge ${usage.isLive ? 'status-badge--live' : 'status-badge--snapshot'}`}>
                <Radio size={13} className={usage.isLive ? 'pulse-icon' : ''} />
                {usage.isLive ? s.live : s.snapshot}
              </span>
              <span className="sync-time mono-label">{fmt(s.lastSync, { time: formatSyncTime(usage.syncedAt) })}</span>
              <button type="button" className="btn btn--glass btn--sm" onClick={onRefresh} disabled={refreshing}>
                <RefreshCw size={14} className={refreshing ? 'spin' : ''} />
                {refreshing ? s.loading : s.refresh}
              </button>
            </div>
          }
        />

        <div className="kpi-grid">
          {[
            { icon: Smartphone, label: s.cards.totalDevices, value: usage.all.total.devices, sub: 'Devices' },
            { icon: Zap, label: s.cards.totalLogins, value: usage.all.total.loginCount, sub: 'Total uses' },
            { icon: Activity, label: s.cards.todayDevices, value: usage.all.today.activeDevices, sub: usage.all.today.date },
            { icon: TrendingUp, label: s.cards.todayLogins, value: usage.all.today.loginCount, sub: usage.all.today.date },
          ].map((card, idx) => {
            const Icon = card.icon;
            return (
              <motion.div
                key={card.label}
                className="kpi-card"
                initial={{ opacity: 0, y: 16 }}
                whileInView={{ opacity: 1, y: 0 }}
                viewport={{ once: true }}
                transition={{ delay: idx * 0.06 }}
              >
                <div className="kpi-card__top">
                  <span className="kpi-card__icon"><Icon size={17} /></span>
                  <span className="kpi-card__sub mono-label">{card.sub}</span>
                </div>
                <div className="kpi-card__value">
                  <NumberFlow value={card.value} locales={tag} />
                </div>
                <div className="kpi-card__label">{card.label}</div>
              </motion.div>
            );
          })}
        </div>

        <div className="chart-card">
          <div className="chart-card__header">
            <div>
              <h3><LineChart size={18} /> {s.chartTitle}</h3>
              <p>{s.chartSub} · {fmt(s.historyMeta, { from: usage.history.from, to: usage.history.to, days: usage.history.points.length })}</p>
            </div>

            <div className="chart-controls">
              <div className="segmented-tabs chart-metric-tabs">
                <button
                  type="button"
                  className={metric === 'logins' ? 'is-active' : ''}
                  onClick={() => setMetric('logins')}
                >
                  {s.metricLogins}
                </button>
                <button
                  type="button"
                  className={metric === 'devices' ? 'is-active' : ''}
                  onClick={() => setMetric('devices')}
                >
                  {s.metricDevices}
                </button>
              </div>

              <div className="range-pills">
                {(['7', '14', '30', 'all'] as RangeKey[]).map((r) => (
                  <button
                    type="button"
                    key={r}
                    className={range === r ? 'is-active' : ''}
                    onClick={() => setRange(r)}
                  >
                    {r === '7' ? s.range7 : r === '14' ? s.range14 : r === '30' ? s.range30 : s.rangeAll}
                  </button>
                ))}
              </div>

              <div className="chart-mini-toggles">
                <div className="segmented-tabs chart-mode-tabs">
                  <button type="button" className={mode === 'curve' ? 'is-active' : ''} onClick={() => setMode('curve')} title={s.curve}>
                    <LineChart size={13} /> <span>{s.curve}</span>
                  </button>
                  <button type="button" className={mode === 'bar' ? 'is-active' : ''} onClick={() => setMode('bar')} title={s.bar}>
                    <BarChart3 size={13} /> <span>{s.bar}</span>
                  </button>
                </div>
                <button
                  type="button"
                  className={`avg-toggle ${showAvg ? 'is-active' : ''}`}
                  onClick={() => setShowAvg((v) => !v)}
                >
                  <Check size={11} /> {s.avgLine}
                </button>
              </div>
            </div>
          </div>

          <div className="chart-summary-strip">
            <div>
              <span>{s.cards.rangeSum}</span>
              <strong>{nf(stats.sum)}</strong>
            </div>
            <div>
              <span>{s.cards.rangeDevices}</span>
              <strong>{metric === 'devices' ? nf(stats.sum) : nf(rangeDeviceSum)}</strong>
            </div>
            <div>
              <span>{s.cards.peak}</span>
              <strong>{nf(stats.peak)} <small>({visible[stats.peakI] ? formatShortDate(visible[stats.peakI].date) : '—'})</small></strong>
            </div>
            <div>
              <span>{s.cards.average}</span>
              <strong>{nf(stats.avg)}</strong>
            </div>
          </div>

          <div className="usage-chart-wrap" ref={boxRef}>
            {visible.length === 0 ? (
              <div className="chart-empty">{s.emptyMetric}</div>
            ) : (
              <svg
                className="usage-chart-svg"
                viewBox={`0 0 ${width} ${height}`}
                width="100%"
                height={height}
                role="img"
                aria-label={s.chartTitle}
                tabIndex={0}
                onKeyDown={(e) => {
                  if (e.key === 'ArrowRight') {
                    e.preventDefault();
                    setActiveIdx((i) => Math.min(visible.length - 1, (i ?? 0) + 1));
                  } else if (e.key === 'ArrowLeft') {
                    e.preventDefault();
                    setActiveIdx((i) => Math.max(0, (i ?? 1) - 1));
                  } else if (e.key === 'Escape') {
                    setPinnedIdx(null);
                    setActiveIdx(null);
                  }
                }}
              >
                <defs>
                  <linearGradient id="usageAreaGrad" x1="0" y1="0" x2="0" y2="1">
                    <stop offset="0%" stopColor="var(--accent)" stopOpacity="0.34" />
                    <stop offset="65%" stopColor="var(--accent)" stopOpacity="0.06" />
                    <stop offset="100%" stopColor="var(--accent)" stopOpacity="0" />
                  </linearGradient>
                  <linearGradient id="usageLineGrad" x1="0" y1="0" x2="1" y2="0">
                    <stop offset="0%" stopColor="var(--accent)" />
                    <stop offset="100%" stopColor="var(--accent-2)" />
                  </linearGradient>
                  <linearGradient id="usageBarGrad" x1="0" y1="0" x2="0" y2="1">
                    <stop offset="0%" stopColor="var(--accent-2)" />
                    <stop offset="100%" stopColor="var(--accent)" stopOpacity="0.45" />
                  </linearGradient>
                  <filter id="lineGlow" x="-20%" y="-20%" width="140%" height="140%">
                    <feGaussianBlur stdDeviation="4" result="blur" />
                    <feMerge>
                      <feMergeNode in="blur" />
                      <feMergeNode in="SourceGraphic" />
                    </feMerge>
                  </filter>
                </defs>

                {/* grid */}
                {yTicks.map((tick, i) => (
                  <g key={i}>
                    <line
                      x1={pad.l}
                      x2={width - pad.r}
                      y1={tick.y}
                      y2={tick.y}
                      stroke="var(--border)"
                      strokeDasharray={i === 0 ? undefined : '4 5'}
                    />
                    <text x={pad.l - 10} y={tick.y + 4} textAnchor="end" className="chart-tick-text">
                      {Math.round(tick.v)}
                    </text>
                  </g>
                ))}

                {/* x labels */}
                {xTickIndices.map((i) => (
                  <text
                    key={i}
                    x={coords[i]?.x || 0}
                    y={height - 12}
                    textAnchor="middle"
                    className="chart-tick-text"
                  >
                    {formatShortDate(visible[i]?.date || '')}
                  </text>
                ))}

                {/* average line */}
                {showAvg && stats.avg > 0 && (
                  <g>
                    <line
                      x1={pad.l}
                      x2={width - pad.r}
                      y1={bottomY - (stats.avg / maxVal) * plotH}
                      y2={bottomY - (stats.avg / maxVal) * plotH}
                      stroke="var(--accent-2)"
                      strokeOpacity="0.55"
                      strokeDasharray="6 5"
                      strokeWidth="1.4"
                    />
                    <text
                      x={width - pad.r - 4}
                      y={bottomY - (stats.avg / maxVal) * plotH - 6}
                      textAnchor="end"
                      className="chart-avg-label"
                    >
                      {s.avgLine} {nf(stats.avg)}
                    </text>
                  </g>
                )}

                {mode === 'curve' ? (
                  <>
                    <motion.path
                      d={areaD}
                      fill="url(#usageAreaGrad)"
                      key={`area-${range}-${metric}-${visible.length}`}
                      initial={{ opacity: 0 }}
                      animate={{ opacity: 1 }}
                      transition={{ duration: 0.9 }}
                    />
                    <motion.path
                      d={lineD}
                      fill="none"
                      stroke="url(#usageLineGrad)"
                      strokeWidth={width < 560 ? 2.4 : 3}
                      strokeLinecap="round"
                      filter="url(#lineGlow)"
                      key={`line-${range}-${metric}-${visible.length}`}
                      initial={{ pathLength: 0, opacity: 0.6 }}
                      animate={{ pathLength: 1, opacity: 1 }}
                      transition={{ duration: 1.1, ease: [0.22, 1, 0.36, 1] }}
                    />
                  </>
                ) : (
                  visible.map((p, i) => {
                    const c = coords[i];
                    const h = Math.max(2, bottomY - c.y);
                    const highlighted = shownIdx === i;
                    return (
                      <motion.rect
                        key={`${p.date}-${i}`}
                        x={c.x - barW / 2}
                        rx={Math.min(3, barW / 3)}
                        width={barW}
                        initial={{ height: 0, y: bottomY }}
                        animate={{
                          height: h,
                          y: c.y,
                          opacity: shownIdx === null || highlighted ? 0.95 : 0.45,
                        }}
                        transition={{ duration: 0.45, delay: Math.min(i * 0.008, 0.4) }}
                        fill="url(#usageBarGrad)"
                      />
                    );
                  })
                )}

                {/* peak marker */}
                {visible.length > 0 && coords[stats.peakI] && shownIdx !== stats.peakI && (
                  <g>
                    <circle
                      cx={coords[stats.peakI].x}
                      cy={coords[stats.peakI].y}
                      r={5}
                      fill="var(--bg-elevated)"
                      stroke="var(--accent-2)"
                      strokeWidth={2}
                    />
                    <text
                      x={Math.min(width - pad.r - 22, Math.max(pad.l + 22, coords[stats.peakI].x))}
                      y={Math.max(14, coords[stats.peakI].y - 11)}
                      textAnchor="middle"
                      className="chart-peak-label"
                    >
                      {s.peakLabel} {stats.peak}
                    </text>
                  </g>
                )}

                {/* crosshair */}
                {shownCoord && (
                  <g>
                    <line
                      x1={shownCoord.x}
                      x2={shownCoord.x}
                      y1={pad.t - 6}
                      y2={bottomY}
                      stroke="var(--accent)"
                      strokeOpacity="0.5"
                      strokeDasharray="3 4"
                    />
                    <circle cx={shownCoord.x} cy={shownCoord.y} r={9} fill="var(--accent)" fillOpacity="0.18" />
                    <circle
                      cx={shownCoord.x}
                      cy={shownCoord.y}
                      r={4.5}
                      fill="var(--accent)"
                      stroke="var(--bg-elevated)"
                      strokeWidth={2}
                    />
                  </g>
                )}

                {/* interaction overlay */}
                <rect
                  x={pad.l}
                  y={pad.t}
                  width={plotW}
                  height={plotH}
                  fill="transparent"
                  style={{ cursor: 'crosshair' }}
                  onPointerMove={(e) => {
                    const i = resolveIndexFromClientX(e.clientX);
                    if (i !== null) setActiveIdx(i);
                  }}
                  onPointerLeave={() => setActiveIdx(null)}
                  onClick={(e) => {
                    const i = resolveIndexFromClientX(e.clientX);
                    if (i === null) return;
                    setPinnedIdx((prev) => (prev === i ? null : i));
                  }}
                />
              </svg>
            )}

            {shownPoint && shownCoord && (
              <div
                className={`chart-tooltip ${shownCoord.y <= 128 ? 'chart-tooltip--below' : ''} ${pinnedIdx !== null ? 'chart-tooltip--pinned' : ''}`}
                style={{
                  left: `${Math.min(width - 92, Math.max(92, shownCoord.x))}px`,
                  top: `${shownCoord.y <= 128 ? shownCoord.y + 16 : shownCoord.y - 14}px`,
                }}
              >
                <div className="chart-tooltip__date">
                  <CalendarDays size={12} /> {shownPoint.date}
                  {pinnedIdx !== null && <Pin size={11} className="pin-accent" />}
                </div>
                <div className="chart-tooltip__row">
                  <span>{s.metricLogins}</span>
                  <strong>{nf(shownPoint.loginCount)}</strong>
                </div>
                <div className="chart-tooltip__row">
                  <span>{s.metricDevices}</span>
                  <strong>
                    {shownPoint.deviceCount !== null ? nf(shownPoint.deviceCount) : s.nullDevice}
                  </strong>
                </div>
                {pinnedIdx !== null && (
                  <button
                    type="button"
                    className="chart-tooltip__unpin"
                    onClick={() => setPinnedIdx(null)}
                  >
                    {s.unpin}
                  </button>
                )}
              </div>
            )}
          </div>

          <div className="chart-footer">
            <span className="chart-hint">
              {pinnedIdx !== null ? s.pinned : s.pinHint}
              {skippedNull > 0 && metric === 'devices' ? ` · ${s.nullDevice}` : ''}
            </span>
            <div className="chart-api-links">
              <a href="https://agent.ai.baiccb.cn/api/use/get.php?type=all" target="_blank" rel="noreferrer">
                type=all <ArrowUpRight size={12} />
              </a>
              <a href="https://agent.ai.baiccb.cn/api/use/get.php?type=history&days=365" target="_blank" rel="noreferrer">
                type=history <ArrowUpRight size={12} />
              </a>
            </div>
          </div>
        </div>

        {!usage.isLive && <p className="stats-snapshot-note">{s.snapshotNote}</p>}
      </div>
    </section>
  );
};
