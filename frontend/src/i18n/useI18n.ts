import { createContext, useContext } from 'react';
import type { Dictionary, Language } from './types';

export interface I18nContextValue {
  lang: Language;
  setLang: (next: Language) => void;
  t: Dictionary;
  translateApiError: (error: unknown, fallback: string) => string;
}

export const I18nContext = createContext<I18nContextValue | null>(null);

export function useI18n(): I18nContextValue {
  const ctx = useContext(I18nContext);
  if (!ctx) {
    throw new Error('useI18n must be used within I18nProvider');
  }
  return ctx;
}
