import { useState } from 'react';
import { ApiError } from '../api/client';
import { useChargingWindow } from '../hooks/useEnergy';
import { crossesGridMidnight, formatGridDateTime } from '../utils/dateTime';

const HOUR_OPTIONS = [1, 2, 3, 4, 5, 6] as const;

export interface BookingDraft {
  startTime: string;
  durationHours: number;
}

interface OptimalWindowSectionProps {
  onUseWindow: (draft: BookingDraft) => void;
}

function getWindowErrorMessage(error: unknown): string {
  if (error instanceof ApiError) {
    if (error.code === 'FORECAST_UNAVAILABLE' || error.status === 503) {
      return `Charging window forecast is currently unavailable (${error.code}). Please try again later.`;
    }
    return `${error.code}: ${error.message}`;
  }
  if (error instanceof Error) {
    return error.message;
  }
  return 'Failed to calculate optimal charging window.';
}

export function OptimalWindowSection({ onUseWindow }: OptimalWindowSectionProps) {
  const [hours, setHours] = useState<number>(2);
  const windowQuery = useChargingWindow(hours);

  return (
    <section>
      <h2>2. Optimal Charging Window (1-6h)</h2>

      <div>
        <p>Select charging duration:</p>
        <div role="group" aria-label="Charging duration in hours">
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
          {hours} {hours === 1 ? 'hour' : 'hours'} = {hours * 2} continuous 30-minute forecast slots
        </p>
      </div>

      {windowQuery.isPending && <p role="status">Searching for the cleanest charging window...</p>}

      {windowQuery.isError && (
        <div role="alert">
          <p>{getWindowErrorMessage(windowQuery.error)}</p>
          <button
            type="button"
            onClick={() => windowQuery.refetch()}
            disabled={windowQuery.isFetching}
          >
            {windowQuery.isFetching ? 'Retrying...' : 'Retry'}
          </button>
        </div>
      )}

      {windowQuery.isSuccess && (
        <article>
          {windowQuery.isFetching && <p role="status">Updating window...</p>}

          <p>
            Average clean energy share:{' '}
            <strong>{windowQuery.data.cleanenergypercentage.toFixed(2)}%</strong>
          </p>
          <p>
            Start: <strong>{formatGridDateTime(windowQuery.data.start)}</strong>
          </p>
          <p>
            End: <strong>{formatGridDateTime(windowQuery.data.end)}</strong>
          </p>

          {crossesGridMidnight(windowQuery.data.start, windowQuery.data.end) && (
            <p>
              <strong>Crosses midnight (+1 day)</strong>
            </p>
          )}

          {windowQuery.data.partialdata && (
            <p role="note">
              Calculated with partial or cached forecast data ({windowQuery.data.timeframe}h window).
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
            Use this window in booking
          </button>
        </article>
      )}
    </section>
  );
}
