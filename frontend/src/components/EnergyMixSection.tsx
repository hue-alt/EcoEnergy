import { ApiError } from '../api/client';
import { useEnergyMix } from '../hooks/useEnergy';
import { useI18n } from '../i18n/useI18n';
import { FUEL_META, type DailyEnergyReport, type FuelType } from '../types/api';

const FUEL_ORDER: FuelType[] = [
  'WIND',
  'SOLAR',
  'NUCLEAR',
  'HYDRO',
  'BIOMASS',
  'GAS',
  'COAL',
  'IMPORTS',
  'OTHER',
];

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
    <article>
      <h3>
        {dayTitle} ({day.currentdate}) {isCleanest && `[${t.energyMix.cleanestBadge}]`}
      </h3>
      <p>
        {t.energyMix.cleanEnergy}: <strong>{day.cleanenergypercentage.toFixed(2)}%</strong> ·{' '}
        {t.energyMix.slots}: {day.slotscount}/48 (
        {day.complete ? t.energyMix.complete : t.energyMix.partial})
      </p>

      {day.slotscount === 0 ? (
        <p>{t.energyMix.noSlotsForDay}</p>
      ) : (
        <table>
          <thead>
            <tr>
              <th>{t.energyMix.tableFuel}</th>
              <th>{t.energyMix.tableType}</th>
              <th>{t.energyMix.tableShare}</th>
            </tr>
          </thead>
          <tbody>
            {FUEL_ORDER.map((fuel) => {
              const meta = FUEL_META[fuel];
              const share = day.averageshares[fuel] ?? 0;
              return (
                <tr key={fuel}>
                  <td>{t.fuels.names[fuel]}</td>
                  <td>{meta.isClean ? t.fuels.clean : t.fuels.nonClean}</td>
                  <td>{share.toFixed(2)}%</td>
                </tr>
              );
            })}
          </tbody>
        </table>
      )}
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
    <section>
      <h2>{t.energyMix.heading}</h2>

      {energyMixQuery.isPending && <p role="status">{t.energyMix.loading}</p>}

      {energyMixQuery.isError && (
        <div role="alert">
          <p>{formatError(energyMixQuery.error)}</p>
          <button
            type="button"
            onClick={() => energyMixQuery.refetch()}
            disabled={energyMixQuery.isFetching}
          >
            {energyMixQuery.isFetching ? t.energyMix.retrying : t.energyMix.retry}
          </button>
        </div>
      )}

      {energyMixQuery.isSuccess && (
        <div>
          {energyMixQuery.data.data && (
            <p role="status">
              <strong>{t.energyMix.staleCacheWarningTitle}</strong>{' '}
              {t.energyMix.staleCacheWarningBody}
            </p>
          )}

          {energyMixQuery.data.partialdata && (
            <p role="note">
              <strong>{t.energyMix.partialForecastTitle}</strong> {t.energyMix.partialForecastBody}
            </p>
          )}

          {energyMixQuery.data.days.length === 0 ? (
            <p>{t.energyMix.noDailyData}</p>
          ) : (
            energyMixQuery.data.days.map((day, index) => (
              <DayReportView
                key={day.currentdate}
                day={day}
                index={index}
                isCleanest={
                  energyMixQuery.data.cleanestday !== null &&
                  day.currentdate === energyMixQuery.data.cleanestday
                }
              />
            ))
          )}
        </div>
      )}
    </section>
  );
}
