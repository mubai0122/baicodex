import React, { createContext, useContext, useEffect, useMemo, useState } from 'react';
import zhCN from './zh-CN.json';
import zhTW from './zh-TW.json';
import en from './en.json';

export type Locale = 'zh-CN' | 'zh-TW' | 'en';
export type SiteContent = typeof zhCN;

export const LOCALES: { id: Locale; label: string; short: string; tag: string }[] = [
  { id: 'zh-CN', label: '简体中文', short: '简', tag: 'zh-CN' },
  { id: 'zh-TW', label: '繁體中文', short: '繁', tag: 'zh-Hant' },
  { id: 'en', label: 'English', short: 'EN', tag: 'en' },
];

const dictionaries: Record<Locale, SiteContent> = {
  'zh-CN': zhCN,
  'zh-TW': zhTW as SiteContent,
  en: en as SiteContent,
};

export function fmt(template: string, vars: Record<string, string | number> = {}): string {
  return template.replace(/\{(\w+)\}/g, (_, key) => (key in vars ? String(vars[key]) : `{${key}}`));
}

interface I18nContextValue {
  locale: Locale;
  setLocale: (l: Locale) => void;
  t: SiteContent;
  tag: string;
  fmt: typeof fmt;
}

const I18nContext = createContext<I18nContextValue | null>(null);

function getInitialLocale(): Locale {
  try {
    const saved = localStorage.getItem('baicodex-locale');
    if (saved === 'zh-CN' || saved === 'zh-TW' || saved === 'en') return saved;
  } catch {
    // ignore storage access issues
  }
  const nav = (typeof navigator !== 'undefined' ? navigator.language : 'zh-CN').toLowerCase();
  if (nav.startsWith('en')) return 'en';
  if (nav.includes('tw') || nav.includes('hk') || nav.includes('hant')) return 'zh-TW';
  return 'zh-CN';
}

export const I18nProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [locale, setLocaleState] = useState<Locale>(getInitialLocale);

  const setLocale = (l: Locale) => {
    setLocaleState(l);
    try {
      localStorage.setItem('baicodex-locale', l);
    } catch {
      // ignore
    }
  };

  const item = LOCALES.find((x) => x.id === locale) || LOCALES[0];

  useEffect(() => {
    document.documentElement.lang = item.tag;
    document.title = dictionaries[locale].meta.title;
    const desc = document.querySelector('meta[name="description"]');
    if (desc) desc.setAttribute('content', dictionaries[locale].meta.description);
  }, [locale, item.tag]);

  const value = useMemo<I18nContextValue>(
    () => ({
      locale,
      setLocale,
      t: dictionaries[locale],
      tag: item.tag,
      fmt,
    }),
    [locale, item.tag],
  );

  return <I18nContext.Provider value={value}>{children}</I18nContext.Provider>;
};

export function useI18n() {
  const ctx = useContext(I18nContext);
  if (!ctx) throw new Error('useI18n must be used within I18nProvider');
  return ctx;
}
