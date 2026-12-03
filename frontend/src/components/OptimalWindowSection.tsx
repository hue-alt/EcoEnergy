import { useState } from 'react';
import { ApiError } from '../api/client';
import { useChargingWindow } from '../hooks/useEnergy';
import { useI18n } from '../i18n/useI18n';
import { crossesGridMidnight, formatGridDateTime } from '../utils/dateTime';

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
    <section>
      <h2>{t.window.heading}</h2>

      <div>
        <p>{t.window.selectDuration}</p>
        <div role="group" aria-label={t.window.durationGroupLabel}>
          {HOUR_OPTIONS.map((option) => (
            <button
              key={option}
              type="button"
              aria-pressed={hours === option}
              onClick={() => setHours(option)}
            >
              {option}h
            </button>
          ))}
        </div>
        <p>
          {hours} {hours === 1 ? t.window.hourSingular : t.window.hourPlural} = {hours * 2}{' '}
          {t.window.slotsSuffix}
        </p>
      </div>

      {windowQuery.isPending && <p role="status">{t.window.searching}</p>}

      {windowQuery.isError && (
        <div role="alert">
          <p>{formatError(windowQuery.error)}</p>
          <button
            type="button"
            onClick={() => windowQuery.refetch()}
            disabled={windowQuery.isFetching}
          >
            {windowQuery.isFetching ? t.window.retrying : t.window.retry}
          </button>
        </div>
      )}

      {windowQuery.isSuccess && (
        <article>
          {windowQuery.isFetching && <p role="status">{t.window.updating}</p>}

          <p>
            {t.window.avgCleanShare}{' '}
            <strong>{windowQuery.data.cleanenergypercentage.toFixed(2)}%</strong>
          </p>
          <p>
            {t.window.start}{' '}
            <strong>{formatGridDateTime(windowQuery.data.start, lang)}</strong>
          </p>
          <p>
            {t.window.end} <strong>{formatGridDateTime(windowQuery.data.end, lang)}</strong>
          </p>

          {crossesGridMidnight(windowQuery.data.start, windowQuery.data.end) && (
            <p>
              <strong>{t.window.crossesMidnight}</strong>
            </p>
          )}

          {windowQuery.data.partialdata && (
            <p role="note">
              {t.window.partialWindowNote} ({windowQuery.data.timeframe}h)
            </p>
          )}

          <button
            type="button"
            onClick={() =>
              onUseWindow({
                startTime: windowQuery.data.start,
                durationHours: windowQuery.data.timeframe,
              })
            }
          >
            {t.window.useInBooking}
          </button>
        </article>
      )}
    </section>
  );
}
