import { useState, type ReactNode } from 'react';
import { ApiError } from '../api/client';
import type { ErrorCode } from '../types/api';
import { en } from './en';
import { pl } from './pl';
import type { Dictionary, Language } from './types';
import { I18nContext } from './useI18n';

const STORAGE_KEY = 'ecoenergy-lang';

const DICTIONARIES: Record<Language, Dictionary> = {
  pl,
  en,
};

function isErrorCode(value: string, codes: Record<ErrorCode, string>): value is ErrorCode {
  return Object.prototype.hasOwnProperty.call(codes, value);
}

function getInitialLanguage(): Language {
  if (typeof window === 'undefined') {
    return 'pl';
  }
  const saved = window.localStorage.getItem(STORAGE_KEY);
  if (saved === 'pl' || saved === 'en') {
    return saved;
  }
  return 'pl';
}

export function I18nProvider({
  children,
  initialLanguage,
}: {
  children: ReactNode;
  initialLanguage?: Language;
}) {
  const [lang, setLangState] = useState<Language>(() => {
    const resolved = initialLanguage ?? getInitialLanguage();
    if (typeof document !== 'undefined') {
      document.documentElement.lang = resolved;
    }
    return resolved;
  });

  function setLang(next: Language) {
    setLangState(next);
    if (typeof window !== 'undefined') {
      window.localStorage.setItem(STORAGE_KEY, next);
    }
    if (typeof document !== 'undefined') {
      document.documentElement.lang = next;
    }
  }

  const t = DICTIONARIES[lang];

  function translateApiError(error: unknown, fallback: string): string {
    if (error instanceof ApiError) {
      if (isErrorCode(error.code, t.errors.codes)) {
        return `${error.code}: ${t.errors.codes[error.code]}`;
      }
      return `${error.code}: ${error.message}`;
    }
    if (error instanceof Error) {
      return error.message;
    }
    return fallback;
  }

  return (
    <I18nContext.Provider value={{ lang, setLang, t, translateApiError }}>
      {children}
    </I18nContext.Provider>
  );
}
