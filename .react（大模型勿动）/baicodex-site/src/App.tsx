import { useCallback, useEffect, useState } from 'react';
import { useI18n } from './i18n';
import { AccentId, ThemeMode } from './types';
import {
  getInitialReleases,
  getInitialUsage,
  loadReleases,
  loadRepoMeta,
  loadUsage,
  ReleasesState,
  RepoMeta,
  UsageState,
} from './services/api';
import { ToastProvider, useToast } from './components/ui/Toast';
import { Navbar } from './components/Navbar';
import { Hero } from './components/Hero';
import { HighlightsBento } from './components/HighlightsBento';
import { MarathonSection } from './components/MarathonSection';
import { BuildSection } from './components/BuildSection';
import { ShowcaseSection } from './components/ShowcaseSection';
import { FeatureMatrix } from './components/FeatureMatrix';
import { UsageStatsSection } from './components/UsageStatsSection';
import { DownloadSection } from './components/DownloadSection';
import { ClosingSections } from './components/ClosingSections';

function getInitialTheme(): ThemeMode {
  try {
    const saved = localStorage.getItem('baicodex-theme');
    if (saved === 'light' || saved === 'dark') return saved;
  } catch {
    // ignore
  }
  return 'dark';
}

function getInitialAccent(): AccentId {
  try {
    const saved = localStorage.getItem('baicodex-accent');
    if (saved === 'glacier' || saved === 'aurora' || saved === 'violet' || saved === 'ember') return saved;
  } catch {
    // ignore
  }
  return 'glacier';
}

const SiteContent: React.FC = () => {
  const { t } = useI18n();
  const { push } = useToast();
  const [theme, setTheme] = useState<ThemeMode>(getInitialTheme);
  const [accent, setAccent] = useState<AccentId>(getInitialAccent);
  const [usage, setUsage] = useState<UsageState>(getInitialUsage);
  const [refreshing, setRefreshing] = useState(false);
  const [releases, setReleases] = useState<ReleasesState>(getInitialReleases);
  const [repoMeta, setRepoMeta] = useState<RepoMeta>({ stars: 40, downloadsLabel: '6k' });

  useEffect(() => {
    document.documentElement.dataset.theme = theme;
    try {
      localStorage.setItem('baicodex-theme', theme);
    } catch {
      // ignore
    }
    const meta = document.querySelector('meta[name="theme-color"]');
    if (meta) meta.setAttribute('content', theme === 'dark' ? '#070b14' : '#f4f7fb');
  }, [theme]);

  useEffect(() => {
    document.documentElement.dataset.accent = accent;
    try {
      localStorage.setItem('baicodex-accent', accent);
    } catch {
      // ignore
    }
  }, [accent]);

  useEffect(() => {
    let alive = true;
    loadUsage(false).then((u) => {
      if (alive) setUsage(u);
    });
    loadReleases().then((r) => {
      if (alive) setReleases(r);
    });
    loadRepoMeta().then((m) => {
      if (alive) setRepoMeta(m);
    });
    return () => {
      alive = false;
    };
  }, []);

  const handleRefreshUsage = useCallback(async () => {
    setRefreshing(true);
    const next = await loadUsage(true);
    setUsage(next);
    setRefreshing(false);
    if (next.isLive) push(t.toast.refreshed, 'ok');
    else push(t.toast.refreshFallback, 'warn');
  }, [push, t.toast.refreshed, t.toast.refreshFallback]);

  return (
    <div className="site-shell">
      <a href="#main" className="skip-link">{t.meta.skip}</a>
      <Navbar
        theme={theme}
        onToggleTheme={() => setTheme((th) => (th === 'dark' ? 'light' : 'dark'))}
        accent={accent}
        onAccent={setAccent}
        stars={repoMeta.stars}
      />
      <main id="main">
        <Hero theme={theme} accent={accent} releases={releases} />
        <HighlightsBento theme={theme} accent={accent} />
        <MarathonSection />
        <BuildSection />
        <ShowcaseSection theme={theme} />
        <FeatureMatrix />
        <UsageStatsSection usage={usage} refreshing={refreshing} onRefresh={handleRefreshUsage} />
        <DownloadSection releases={releases} repoMeta={repoMeta} />
        <ClosingSections />
      </main>
    </div>
  );
};

export default function App() {
  return (
    <ToastProvider>
      <SiteContent />
    </ToastProvider>
  );
}
