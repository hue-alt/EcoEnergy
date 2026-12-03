import { ApiError } from '../api/client';
import { useEnergyMix } from '../hooks/useEnergy';
import { useI18n } from '../i18n/useI18n';
import type { DailyEnergyReport } from '../types/api';
import { DayEnergyDonut, EnergySourcesLegend } from './EnergySourcesChart';

interface DayReportViewProps {
  day: DailyEnergyReport;
  index: number;
  isCleanest: boolean;
}

function DayReportView({ day, index, isCleanest }: DayReportViewProps) {
  const { t } = useI18n();

  let dayTitle = `${t.energyMix.dayPrefix} ${index + 1}`;
  if (index === 0) {
    dayTitle = t.energyMix.today;
  } else if (index === 1) {
    dayTitle = t.energyMix.tomorrow;
  } else if (index === 2) {
    dayTitle = t.energyMix.dayAfter;
  }

  return (
    <article className="card day-card">
      <div className="day-card-info">
        <div className="card-top">
          <h3>
            {dayTitle} · {day.currentdate}
            {isCleanest && <span className="badge">{t.energyMix.cleanestBadge}</span>}
          </h3>
        </div>

        <p className={isCleanest ? 'price price-cleanest' : 'price'}>
          {day.cleanenergypercentage.toFixed(2)}%
        </p>
        <p className="slots-label">
          {day.slotscount}/48 {t.energyMix.slotsSuffix}
        </p>
      </div>

      <DayEnergyDonut day={day} />
    </article>
  );
}

export function EnergyMixSection() {
  const { t, translateApiError } = useI18n();
  const energyMixQuery = useEnergyMix();

  function formatError(error: unknown): string {
    if (error instanceof ApiError && (error.code === 'FORECAST_UNAVAILABLE' || error.status === 503)) {
      return t.errors.forecastUnavailable;
    }
    return translateApiError(error, t.errors.genericEnergy);
  }

  return (
    <section className="events" aria-label={t.energyMix.heading}>
      {energyMixQuery.isPending && <p role="status">{t.energyMix.loading}</p>}

      {energyMixQuery.isError && (
        <div role="alert" className="alert">
          <p>{formatError(energyMixQuery.error)}</p>
          <button
            type="button"
            className="button-outline"
            onClick={() => energyMixQuery.refetch()}
            disabled={energyMixQuery.isFetching}
          >
            {energyMixQuery.isFetching ? t.energyMix.retrying : t.energyMix.retry}
          </button>
        </div>
      )}

      {energyMixQuery.isSuccess && (
        <>
          {energyMixQuery.data.data && (
            <p role="status" className="notice notice-warn">
              <strong>{t.energyMix.staleCacheWarningTitle}</strong>{' '}
              {t.energyMix.staleCacheWarningBody}
            </p>
          )}

          {energyMixQuery.data.days.length === 0 ? (
            <p>{t.energyMix.noDailyData}</p>
          ) : (
            <>
              <div className="events-list">
                {energyMixQuery.data.days.map((day, index) => (
                  <DayReportView
                    key={day.currentdate}
                    day={day}
                    index={index}
                    isCleanest={
                      energyMixQuery.data.cleanestday !== null &&
                      day.currentdate === energyMixQuery.data.cleanestday
                    }
                  />
                ))}
              </div>
              <EnergySourcesLegend />
            </>
          )}
        </>
      )}
    </section>
  );
}
