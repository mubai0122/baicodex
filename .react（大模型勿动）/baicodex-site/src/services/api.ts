import usageSnapshot from '../data/usage-snapshot.json';
import releasesFallback from '../data/releases-fallback.json';

export interface UsageAll {
  today: { date: string; loginCount: number; activeDevices: number };
  total: { devices: number; loginCount: number };
}

export interface UsagePoint {
  date: string;
  loginCount: number;
  deviceCount: number | null;
}

export interface UsageHistory {
  days: number;
  from: string;
  to: string;
  sum: number;
  sumDevices: number;
  points: UsagePoint[];
}

export interface UsageState {
  all: UsageAll;
  history: UsageHistory;
  isLive: boolean;
  syncedAt: string;
}

export interface ReleaseAsset {
  name: string;
  browser_download_url: string;
  size: number;
  sizeLabel: string;
  sha256: string;
  updatedAt: string;
  downloadCount: number;
}

export interface ReleaseItem {
  tagName: string;
  name: string;
  htmlUrl: string;
  publishedAt: string;
  body: string;
  summary: string;
  assets: ReleaseAsset[];
  prerelease: boolean;
  downloadCount: number;
}

export interface ReleasesState {
  items: ReleaseItem[];
  isLive: boolean;
  syncedAt: string;
  totalDownloads: number | null;
}

export interface RepoMeta {
  stars: number;
  downloadsLabel: string;
}

const USAGE_BASE = 'https://agent.ai.baiccb.cn/api/use/get.php';
const RELEASES_API = 'https://api.github.com/repos/mubai0122/baicodex/releases?per_page=100';

async function fetchJson(url: string, timeout = 8000, headers: Record<string, string> = {}) {
  const controller = new AbortController();
  const timer = window.setTimeout(() => controller.abort(), timeout);
  try {
    const res = await fetch(url, {
      signal: controller.signal,
      headers,
      mode: 'cors',
      cache: 'no-store',
    });
    if (!res.ok) throw new Error(`HTTP ${res.status}`);
    return await res.json();
  } finally {
    window.clearTimeout(timer);
  }
}

export function formatBytes(bytes: number): string {
  if (!bytes || bytes <= 0) return '';
  const mb = bytes / (1024 * 1024);
  return `${mb.toFixed(1)} MB`;
}

export function cleanSummary(body: string): string {
  if (!body) return '';
  const skip = new Set(['本次重点', '本次更新覆盖面较大，无重点，详情请查看详细更新日志。']);
  const lines = body
    .split('\n')
    .map((l) => l.replace(/^#+\s*/, '').replace(/^[-*]\s*/, '').trim())
    .filter((l) => l.length >= 4 && !skip.has(l) && !l.startsWith('<!--'));
  return lines.slice(0, 7).join(' · ').slice(0, 320);
}

function snapshotUsage(): UsageState {
  return {
    all: usageSnapshot.all.data as UsageAll,
    history: usageSnapshot.history.data.history as UsageHistory,
    isLive: false,
    syncedAt: usageSnapshot.snapshotAt,
  };
}

export function getInitialUsage(): UsageState {
  return snapshotUsage();
}

export async function loadUsage(force = false): Promise<UsageState> {
  const bust = force ? `&_=${Date.now()}` : '';
  try {
    const [allRes, histRes] = await Promise.all([
      fetchJson(`${USAGE_BASE}?type=all${bust}`, 8000),
      fetchJson(`${USAGE_BASE}?type=history&days=365${bust}`, 8000),
    ]);
    const all = allRes?.data as UsageAll | undefined;
    const history = histRes?.data?.history as UsageHistory | undefined;
    if (
      allRes?.code !== 200 ||
      histRes?.code !== 200 ||
      !all?.today ||
      !all?.total ||
      !history ||
      !Array.isArray(history.points) ||
      history.points.length === 0
    ) {
      throw new Error('Unexpected usage payload');
    }
    return { all, history, isLive: true, syncedAt: new Date().toISOString() };
  } catch {
    return snapshotUsage();
  }
}

function normalizeApiRelease(raw: Record<string, unknown>): ReleaseItem {
  const tag = String(raw.tag_name || 'unknown');
  const rawAssets = Array.isArray(raw.assets) ? (raw.assets as Record<string, unknown>[]) : [];
  const assets: ReleaseAsset[] = rawAssets.map((a) => {
    const size = Number(a.size || 0);
    const digest = typeof a.digest === 'string' ? a.digest : '';
    return {
      name: String(a.name || ''),
      browser_download_url: String(a.browser_download_url || ''),
      size,
      sizeLabel: formatBytes(size),
      sha256: digest.startsWith('sha256:') ? digest.slice(7) : '',
      updatedAt: String(a.updated_at || raw.published_at || ''),
      downloadCount: Number(a.download_count || 0),
    };
  });
  const body = String(raw.body || '');
  const downloadCount = assets.reduce((acc, a) => acc + a.downloadCount, 0);
  return {
    tagName: tag,
    name: String(raw.name || tag),
    htmlUrl: String(raw.html_url || `https://github.com/mubai0122/baicodex/releases/tag/${tag}`),
    publishedAt: String(raw.published_at || ''),
    body,
    summary: cleanSummary(body),
    assets,
    prerelease: Boolean(raw.prerelease),
    downloadCount,
  };
}

function snapshotReleases(): ReleasesState {
  const items: ReleaseItem[] = (releasesFallback as Array<Record<string, unknown>>).map((r) => ({
    tagName: String(r.tag_name || ''),
    name: String(r.name || r.tag_name || ''),
    htmlUrl: String(r.html_url || ''),
    publishedAt: String(r.published_at || ''),
    body: String(r.body || ''),
    summary: String(r.summary || cleanSummary(String(r.body || ''))),
    prerelease: Boolean(r.prerelease),
    downloadCount: 0,
    assets: ((r.assets as Array<Record<string, unknown>>) || []).map((a) => ({
      name: String(a.name || ''),
      browser_download_url: String(a.browser_download_url || ''),
      size: Number(a.size || 0),
      sizeLabel: String(a.size_label || formatBytes(Number(a.size || 0))),
      sha256: String(a.sha256 || ''),
      updatedAt: String(a.updated_at || r.published_at || ''),
      downloadCount: Number(a.download_count || 0),
    })),
  }));
  return { items, isLive: false, syncedAt: '2026-12-28T14:07:06Z', totalDownloads: null };
}

export function getInitialReleases(): ReleasesState {
  return snapshotReleases();
}

export async function loadReleases(): Promise<ReleasesState> {
  try {
    const raw = await fetchJson(RELEASES_API, 8000, { Accept: 'application/vnd.github+json' });
    if (!Array.isArray(raw)) throw new Error('Invalid releases payload');
    const filtered = (raw as Record<string, unknown>[]).filter((r) => !r.draft);
    const items = filtered.map(normalizeApiRelease);
    if (!items.length) throw new Error('Empty releases');
    const nonPre = items.filter((i) => !i.prerelease);
    const pool = nonPre.length ? nonPre : items;
    const totalDownloads = pool.reduce((acc, i) => acc + i.downloadCount, 0);
    return {
      items,
      isLive: true,
      syncedAt: new Date().toISOString(),
      totalDownloads: totalDownloads > 0 ? totalDownloads : null,
    };
  } catch {
    return snapshotReleases();
  }
}

export async function loadRepoMeta(): Promise<RepoMeta> {
  try {
    const [starsRes, dlRes] = await Promise.all([
      fetchJson('https://img.shields.io/github/stars/mubai0122/baicodex.json', 6000),
      fetchJson('https://img.shields.io/github/downloads/mubai0122/baicodex/total.json', 6000),
    ]);
    const stars = Number(String(starsRes.value ?? starsRes.message ?? '40').replace(/[^0-9]/g, '')) || 40;
    const downloadsLabel = String(dlRes.message || '6k');
    return { stars, downloadsLabel };
  } catch {
    return { stars: 40, downloadsLabel: '6k' };
  }
}

export function formatReleaseDate(iso: string, locale: string): string {
  if (!iso) return '—';
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return iso.slice(0, 10);
  return new Intl.DateTimeFormat(locale, { year: 'numeric', month: 'short', day: 'numeric' }).format(d);
}

export function pickArchAsset(assets: ReleaseAsset[], arch: 'v8a' | 'v7a'): ReleaseAsset | undefined {
  const apkAssets = assets.filter((a) => a.name.toLowerCase().endsWith('.apk'));
  return (
    apkAssets.find((a) => a.name.toLowerCase().includes(arch)) ||
    apkAssets[arch === 'v8a' ? 0 : apkAssets.length - 1] ||
    assets[0]
  );
}
