export type ThemeMode = 'dark' | 'light';
export type AccentId = 'glacier' | 'aurora' | 'violet' | 'ember';

export interface AccentPreset {
  id: AccentId;
  primary: string;
  secondary: string;
  names: Record<'zh-CN' | 'zh-TW' | 'en', string>;
}

export const ACCENTS: AccentPreset[] = [
  { id: 'glacier', primary: '#4f8cff', secondary: '#22d3ee', names: { 'zh-CN': '冰川蓝', 'zh-TW': '冰川藍', en: 'Glacier Blue' } },
  { id: 'aurora', primary: '#10b981', secondary: '#06b6d4', names: { 'zh-CN': '极光青', 'zh-TW': '極光青', en: 'Aurora Teal' } },
  { id: 'violet', primary: '#8b5cf6', secondary: '#d946ef', names: { 'zh-CN': '星云紫', 'zh-TW': '星雲紫', en: 'Nebula Violet' } },
  { id: 'ember', primary: '#f97316', secondary: '#f43f5e', names: { 'zh-CN': '落日琥珀', 'zh-TW': '落日琥珀', en: 'Solar Amber' } },
];
