import React, { useMemo, useState } from 'react';
import { AnimatePresence, motion } from 'motion/react';
import {
  BookOpen,
  Check,
  CheckCircle2,
  ChevronDown,
  Code2,
  Copy,
  Download,
  ExternalLink,
  FileCheck2,
  Github,
  Globe2,
  Hash,
  Languages,
  Package,
  Scale,
  ShieldCheck,
  Smartphone,
  Star,
  Terminal,
} from 'lucide-react';
import NumberFlow from '@number-flow/react';
import { useI18n, fmt } from '../i18n';
import {
  formatReleaseDate,
  pickArchAsset,
  ReleasesState,
  RepoMeta,
} from '../services/api';
import { Reveal, SectionHeading, SpotlightCard } from './ui/MotionPrimitives';
import { LogoMark } from './ui/LogoMark';
import { copyText } from '../utils/assets';
import { useToast } from './ui/Toast';

interface DownloadProps {
  releases: ReleasesState;
  repoMeta: RepoMeta;
}

const QUICK_ICONS = [Github, BookOpen, Languages, Terminal];

export const DownloadSection: React.FC<DownloadProps> = ({ releases, repoMeta }) => {
  const { t, tag } = useI18n();
  const d = t.download;
  const { push } = useToast();

  const [arch, setArch] = useState<'v8a' | 'v7a'>('v8a');
  const [openRelease, setOpenRelease] = useState<number | null>(0);
  const [showMore, setShowMore] = useState(false);
  const [showBuildNotes, setShowBuildNotes] = useState(false);
  const [copiedSha, setCopiedSha] = useState(false);

  const latest = useMemo(
    () => releases.items.find((r) => !r.prerelease) || releases.items[0],
    [releases.items],
  );

  const tagName = latest?.tagName || 'v4.5.0';
  const htmlUrl = latest?.htmlUrl || 'https://github.com/mubai0122/baicodex/releases/tag/v4.5.0';
  const asset = latest ? pickArchAsset(latest.assets, arch) : undefined;
  const apkUrl =
    asset?.browser_download_url ||
    (arch === 'v8a'
      ? 'https://github.com/mubai0122/baicodex/releases/download/v4.5.0/BaicodexV4.5.0-v8a.apk'
      : 'https://github.com/mubai0122/baicodex/releases/download/v4.5.0/BaicodexV4.5.0-v7a.apk');
  const sizeLabel = asset?.sizeLabel || (arch === 'v8a' ? '27.7 MB' : '24.3 MB');
  const sizeFor = (a: 'v8a' | 'v7a') =>
    (latest ? pickArchAsset(latest.assets, a)?.sizeLabel : '') ||
    (a === 'v8a' ? '27.7 MB' : '24.3 MB');
  const sha256 =
    asset?.sha256 ||
    (arch === 'v8a'
      ? 'adf487012a5835c574b465dee11cae277dbdbd89eb43bf6a6f66b6821cc233ae'
      : '0ea2afee9d535620335c8abb4baf69193630dc5bf22f80ac47a24d2fe1e4f549');

  const handleCopySha = async () => {
    const ok = await copyText(sha256);
    if (ok) {
      push(t.toast.shaCopied);
      setCopiedSha(true);
      window.setTimeout(() => setCopiedSha(false), 2200);
    } else push(t.ui.copyFailed, 'warn');
  };

  const handleCopy = async (text: string, msg: string) => {
    const ok = await copyText(text);
    push(ok ? msg : t.ui.copyFailed, ok ? 'ok' : 'warn');
  };

  const quickHref = (id: string) => {
    if (id === 'repo') return 'https://github.com/mubai0122/baicodex';
    if (id === 'docs') return 'https://agent.ai.baiccb.cn/docs/';
    if (id === 'i18n') return 'https://github.com/mubai0122/baicodex/blob/main/docs/contrib-i18n.md';
    return '';
  };

  const handleQuickCard = (id: string) => {
    if (id === 'build') {
      handleCopy('./gradlew assembleRelease', t.toast.cmdCopied);
      setShowBuildNotes(true);
    }
  };

  const visibleReleases = showMore ? releases.items.slice(0, 15) : releases.items.slice(0, 6);
  const downloadsDisplay =
    releases.totalDownloads !== null
      ? new Intl.NumberFormat(tag, { notation: 'compact', maximumFractionDigits: 1 }).format(releases.totalDownloads)
      : repoMeta.downloadsLabel;

  return (
    <section id="download" className="section download-section">
      <div className="container">
        <SectionHeading eyebrow={d.eyebrow} title={d.title} desc={d.desc} align="center" />

        <div className="download-layout">
          {/* Hero download card */}
          <Reveal className="dl-hero-wrap">
            <div className="dl-hero-card">
              <div className="dl-hero-card__glow" aria-hidden="true" />
              <div className="dl-hero-info">
                <span className="dl-official-pill"><ShieldCheck size={13} /> {d.heroCardTag}</span>

                <div className="dl-app-identity">
                  <div className="dl-logo-frame">
                    <LogoMark size={76} />
                  </div>
                  <div>
                    <div className="dl-version-line">
                      <span className="latest-tag"><Star size={11} /> {d.latest}</span>
                      <h3>{tagName}</h3>
                    </div>
                    <p>{fmt(d.published, { date: formatReleaseDate(latest?.publishedAt || '2026-12-28', tag) })}</p>
                  </div>
                </div>

                <div className="dl-badges">
                  <span><CheckCircle2 size={13} /> Android 7.1 — 18</span>
                  <span><Scale size={13} /> AGPL-3.0</span>
                  <span><Package size={13} /> Kotlin</span>
                </div>

                <div className="dl-why-list">
                  <div><Check size={14} /> {t.hero.trust[0]}</div>
                  <div><Check size={14} /> {t.hero.trust[1]}</div>
                  <div><Check size={14} /> {t.hero.trust[2]}</div>
                </div>

                <div className="dl-quick-steps">
                  {d.quickSteps.map((step, i) => (
                    <div key={step}>
                      <span className="mono-label">0{i + 1}</span>
                      <p>{step}</p>
                    </div>
                  ))}
                </div>

                <div className="dl-clone-block">
                  <span className="mono-label">{d.cloneLabel}</span>
                  <div className="dl-clone-code">
                    <code>git clone https://github.com/mubai0122/baicodex.git</code>
                    <button
                      type="button"
                      onClick={() =>
                        handleCopy('git clone https://github.com/mubai0122/baicodex.git', t.toast.gitCopied)
                      }
                      aria-label={d.copyClone}
                      title={d.copyClone}
                    >
                      <Copy size={14} />
                    </button>
                  </div>
                </div>
              </div>

              <div className="dl-install-panel">
                <h4>{d.archTitle}</h4>
                <div className="arch-options" role="radiogroup" aria-label={d.archTitle}>
                  <button
                    type="button"
                    role="radio"
                    aria-checked={arch === 'v8a'}
                    className={`arch-option ${arch === 'v8a' ? 'is-active' : ''}`}
                    onClick={() => setArch('v8a')}
                  >
                    <span className="arch-radio">{arch === 'v8a' && <i />}</span>
                    <div>
                      <strong>{d.arch64}</strong>
                      <small>{d.arch64Sub}</small>
                    </div>
                    <span className="arch-size">{sizeFor('v8a')}</span>
                  </button>

                  <button
                    type="button"
                    role="radio"
                    aria-checked={arch === 'v7a'}
                    className={`arch-option ${arch === 'v7a' ? 'is-active' : ''}`}
                    onClick={() => setArch('v7a')}
                  >
                    <span className="arch-radio">{arch === 'v7a' && <i />}</span>
                    <div>
                      <strong>{d.arch32}</strong>
                      <small>{d.arch32Sub}</small>
                    </div>
                    <span className="arch-size">{sizeFor('v7a')}</span>
                  </button>
                </div>

                <div className="dl-file-meta">
                  <span>{d.sizeLabel}</span>
                  <strong>{sizeLabel}</strong>
                </div>

                <div className="sha-box">
                  <div className="sha-box__head">
                    <span><Hash size={13} /> {d.shaTitle}</span>
                    <button type="button" onClick={handleCopySha}>
                      {copiedSha ? <Check size={12} /> : <Copy size={12} />}
                      {copiedSha ? t.ui.copied : d.copySha}
                    </button>
                  </div>
                  <code className="sha-value">{sha256}</code>
                  <small>{d.shaHint}</small>
                </div>

                <a href={apkUrl} target="_blank" rel="noreferrer" className="btn btn--primary btn--xl dl-main-btn">
                  <Download size={20} />
                  {fmt(d.downloadBtn, { tag: tagName, arch })}
                </a>

                <div className="dl-secondary-links">
                  <a href={htmlUrl} target="_blank" rel="noreferrer">
                    {d.viewReleases} <ExternalLink size={13} />
                  </a>
                </div>
                <p className="dl-install-tip">{d.installTip}</p>
              </div>
            </div>
          </Reveal>

          {/* Project basics & quick cards */}
          <Reveal className="dl-side" delay={0.08}>
            <SpotlightCard className="project-basics-card">
              <div className="project-basics-head">
                <h3>{d.statsTitle}</h3>
                <a
                  href="https://github.com/mubai0122/baicodex"
                  target="_blank"
                  rel="noreferrer"
                  className="text-link"
                >
                  mubai0122/baicodex <ArrowUpRightIcon />
                </a>
              </div>
              <div className="basics-grid">
                <div className="basic-metric">
                  <Star size={17} />
                  <strong><NumberFlow value={repoMeta.stars} locales={tag} /></strong>
                  <span>{d.stars}</span>
                </div>
                <div className="basic-metric">
                  <Download size={17} />
                  <strong>{releases.totalDownloads !== null ? nfCompact(releases.totalDownloads, tag) : downloadsDisplay}</strong>
                  <span>{d.downloads}</span>
                </div>
                <div className="basic-metric">
                  <Code2 size={17} />
                  <strong className="basic-metric__sm">Kotlin</strong>
                  <span>88.3% · Rust / C++</span>
                </div>
                <div className="basic-metric">
                  <Scale size={17} />
                  <strong className="basic-metric__sm">AGPL-3.0</strong>
                  <span>{d.license}</span>
                </div>
              </div>
            </SpotlightCard>

            <div className="quick-cards-head">
              <h3>{d.quickTitle}</h3>
            </div>
            <div className="quick-cards-grid">
              {d.cards.map((card, idx) => {
                const Icon = QUICK_ICONS[idx] || Code2;
                const inner = (
                  <>
                    <div className="quick-card__top">
                      <span className="quick-card__icon"><Icon size={18} /></span>
                      {card.id === 'build' ? <Copy size={14} /> : <ExternalLink size={14} />}
                    </div>
                    <h4>{card.title}</h4>
                    <p>{card.desc}</p>
                    <code className="quick-card__meta">{card.meta}</code>
                    <span className="quick-card__action">{card.action} <span>→</span></span>
                  </>
                );
                return card.id === 'build' ? (
                  <button type="button" key={card.id} className="quick-card" onClick={() => handleQuickCard(card.id)}>
                    {inner}
                  </button>
                ) : (
                  <a key={card.id} href={quickHref(card.id)} target="_blank" rel="noreferrer" className="quick-card">
                    {inner}
                  </a>
                );
              })}
            </div>

            <div className="dev-build-box">
              <button
                type="button"
                className="dev-build-toggle"
                onClick={() => setShowBuildNotes((v) => !v)}
                aria-expanded={showBuildNotes}
              >
                <span><FileCheck2 size={15} /> {showBuildNotes ? d.buildDetailsClose : d.buildDetails}</span>
                <ChevronDown size={16} className={showBuildNotes ? 'rotate-180' : ''} />
              </button>
              <AnimatePresence initial={false}>
                {showBuildNotes && (
                  <motion.div
                    initial={{ height: 0, opacity: 0 }}
                    animate={{ height: 'auto', opacity: 1 }}
                    exit={{ height: 0, opacity: 0 }}
                    className="dev-build-content"
                  >
                    <div className="dev-build-inner">
                      {d.buildCommands.map((cmd) => (
                        <div className="dev-cmd-row" key={cmd}>
                          <code>$ {cmd}</code>
                          <button
                            type="button"
                            onClick={() => handleCopy(cmd, t.toast.cmdCopied)}
                            aria-label={t.ui.copy}
                          >
                            <Copy size={13} />
                          </button>
                        </div>
                      ))}
                      <p>{d.buildNote}</p>
                    </div>
                  </motion.div>
                )}
              </AnimatePresence>
            </div>
          </Reveal>
        </div>

        {/* Release history */}
        <Reveal className="release-history">
          <div className="release-history__head">
            <div>
              <h3>{d.historyTitle}</h3>
              <p>
                <span className={`status-dot ${releases.isLive ? 'is-live' : ''}`} />
                {releases.isLive ? d.historySubLive : d.historySubSnapshot}
              </p>
            </div>
            <a href="https://github.com/mubai0122/baicodex/releases" target="_blank" rel="noreferrer" className="btn btn--glass btn--sm">
              {d.allReleases} <ExternalLink size={14} />
            </a>
          </div>

          <div className="release-list">
            {visibleReleases.map((r, idx) => {
              const open = openRelease === idx;
              const isLatest = idx === 0 && !r.prerelease;
              const apks = r.assets.filter((a) => a.name.toLowerCase().endsWith('.apk'));
              return (
                <div className={`release-row ${open ? 'is-open' : ''}`} key={r.tagName}>
                  <button
                    type="button"
                    className="release-row__summary"
                    onClick={() => setOpenRelease(open ? null : idx)}
                    aria-expanded={open}
                  >
                    <span className="release-node">
                      <span />
                    </span>
                    <div className="release-row__title">
                      <strong>{r.tagName}</strong>
                      {isLatest && <span className="release-latest-chip">{d.releaseBadge}</span>}
                    </div>
                    <span className="release-date">{formatReleaseDate(r.publishedAt, tag)}</span>
                    <span className="release-assets-count">
                      {fmt(d.assetsLabel, { count: apks.length || r.assets.length })}
                    </span>
                    <ChevronDown size={17} className={`release-chevron ${open ? 'rotate-180' : ''}`} />
                  </button>

                  <AnimatePresence initial={false}>
                    {open && (
                      <motion.div
                        className="release-row__body"
                        initial={{ height: 0, opacity: 0 }}
                        animate={{ height: 'auto', opacity: 1 }}
                        exit={{ height: 0, opacity: 0 }}
                        transition={{ duration: 0.26 }}
                      >
                        <div className="release-row__body-inner">
                          <p>{r.summary || d.genericSummary}</p>
                          {apks.length > 0 && (
                            <div className="release-assets-pills">
                              {apks.map((a) => (
                                <a key={a.name} href={a.browser_download_url} target="_blank" rel="noreferrer" className="asset-pill">
                                  <Download size={13} />
                                  <span>{a.name}</span>
                                  {a.sizeLabel && <small>{a.sizeLabel}</small>}
                                </a>
                              ))}
                            </div>
                          )}
                          <a href={r.htmlUrl} target="_blank" rel="noreferrer" className="text-link">
                            GitHub Release <ExternalLink size={12} />
                          </a>
                        </div>
                      </motion.div>
                    )}
                  </AnimatePresence>
                </div>
              );
            })}
          </div>

          {releases.items.length > 6 && (
            <div className="release-more-row">
              <button type="button" className="btn btn--ghost btn--sm" onClick={() => setShowMore((v) => !v)}>
                {showMore ? d.collapse : `${showMore ? d.collapse : d.expand} (${Math.min(15, releases.items.length)})`}
              </button>
            </div>
          )}
        </Reveal>

        <p className="third-party-note">{d.thirdParty}</p>
      </div>
    </section>
  );
};

const ArrowUpRightIcon = () => <ExternalLink size={12} />;

function nfCompact(n: number, tag: string) {
  return new Intl.NumberFormat(tag, { notation: 'compact', maximumFractionDigits: 1 }).format(n);
}
