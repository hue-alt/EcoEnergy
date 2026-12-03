import { useState } from 'react';
import { ApiError } from '../api/client';
import { useChargingWindow } from '../hooks/useEnergy';
import { useI18n } from '../i18n/useI18n';
import { formatGridDateTime } from '../utils/dateTime';

const HOUR_OPTIONS = [1, 2, 3, 4, 5, 6] as const;

export interface BookingDraft {
  startTime: string;
  durationHours: number;
}

interface OptimalWindowSectionProps {
  onUseWindow: (draft: BookingDraft) => void;
}

export function OptimalWindowSection({ onUseWindow }: OptimalWindowSectionProps) {
  const { lang, t, translateApiError } = useI18n();
  const [hours, setHours] = useState<number>(2);
  const windowQuery = useChargingWindow(hours);

  function formatError(error: unknown): string {
    if (error instanceof ApiError && (error.code === 'FORECAST_UNAVAILABLE' || error.status === 503)) {
      return t.errors.windowUnavailable;
    }
    return translateApiError(error, t.errors.genericWindow);
  }

  return (
    <section className="events">
      <div className="section-bar">
        <h2>{t.window.heading}</h2>

        {windowQuery.isSuccess && (
          <div className="filters" role="group" aria-label={t.window.durationGroupLabel}>
            {HOUR_OPTIONS.map((option) => (
              <button
                key={option}
                type="button"
                className="filter-button"
                aria-pressed={hours === option}
                onClick={() => setHours(option)}
              >
                {option}h
              </button>
            ))}
          </div>
        )}
      </div>

      {windowQuery.isPending && <p role="status">{t.window.searching}</p>}

      {windowQuery.isError && (
        <div role="alert" className="alert">
          <p>{formatError(windowQuery.error)}</p>
          <button
            type="button"
            className="button-outline"
            onClick={() => windowQuery.refetch()}
            disabled={windowQuery.isFetching}
          >
            {windowQuery.isFetching ? t.window.retrying : t.window.retry}
          </button>
        </div>
      )}

      {windowQuery.isSuccess && (
        <div className="summary window-summary">
          <p>
            {t.window.start} <strong>{formatGridDateTime(windowQuery.data.start, lang)}</strong> ·{' '}
            {t.window.end} <strong>{formatGridDateTime(windowQuery.data.end, lang)}</strong> ·{' '}
            {t.window.avgCleanShare}{' '}
            <strong>{windowQuery.data.cleanenergypercentage.toFixed(2)}%</strong>
          </p>

          <button
            type="button"
            className="button"
            onClick={() =>
              onUseWindow({
                startTime: windowQuery.data.start,
                durationHours: windowQuery.data.timeframe,
              })
            }
          >
            {t.window.useInBooking}
          </button>
        </div>
      )}
    </section>
  );
}
