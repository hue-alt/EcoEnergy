import { ApiError } from '../api/client';
import { useEnergyMix } from '../hooks/useEnergy';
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

function getDayTitle(index: number): string {
  if (index === 0) {
    return 'Today';
  }
  if (index === 1) {
    return 'Tomorrow';
  }
  if (index === 2) {
    return 'Day after tomorrow';
  }
  return `Day ${index + 1}`;
}

function getErrorMessage(error: unknown): string {
  if (error instanceof ApiError) {
    if (error.code === 'FORECAST_UNAVAILABLE' || error.status === 503) {
      return `Forecast service is currently unavailable (${error.code}). Please try again in a moment.`;
    }
    return `${error.code}: ${error.message}`;
  }
  if (error instanceof Error) {
    return error.message;
  }
  return 'Failed to load energy mix forecast.';
}

interface DayReportViewProps {
  day: DailyEnergyReport;
  index: number;
  isCleanest: boolean;
}

function DayReportView({ day, index, isCleanest }: DayReportViewProps) {
  return (
    <article>
      <h3>
        {getDayTitle(index)} ({day.currentdate}) {isCleanest && '[Cleanest day to charge]'}
      </h3>
      <p>
        Clean energy: <strong>{day.cleanenergypercentage.toFixed(2)}%</strong> · Slots:{' '}
        {day.slotscount}/48 ({day.complete ? 'complete' : 'partial'})
      </p>

      {day.slotscount === 0 ? (
        <p>No forecast slots available for this day yet.</p>
      ) : (
        <table>
          <thead>
            <tr>
              <th>Fuel</th>
              <th>Type</th>
              <th>Average share</th>
            </tr>
          </thead>
          <tbody>
            {FUEL_ORDER.map((fuel) => {
              const meta = FUEL_META[fuel];
              const share = day.averageshares[fuel] ?? 0;
              return (
                <tr key={fuel}>
                  <td>{meta.label}</td>
                  <td>{meta.isClean ? 'Clean' : 'Non-clean'}</td>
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
  const energyMixQuery = useEnergyMix();

  return (
    <section>
      <h2>1. UK 3-Day Energy Mix (Europe/London)</h2>

      {energyMixQuery.isPending && <p role="status">Loading 3-day energy mix forecast...</p>}

      {energyMixQuery.isError && (
        <div role="alert">
          <p>{getErrorMessage(energyMixQuery.error)}</p>
          <button
            type="button"
            onClick={() => energyMixQuery.refetch()}
            disabled={energyMixQuery.isFetching}
          >
            {energyMixQuery.isFetching ? 'Retrying...' : 'Retry'}
          </button>
        </div>
      )}

      {energyMixQuery.isSuccess && (
        <div>
          {energyMixQuery.data.data && (
            <p role="status">
              <strong>Stale cache fallback:</strong> UK Carbon Intensity API is temporarily
              unavailable — displaying the last saved forecast.
            </p>
          )}

          {energyMixQuery.data.partialdata && (
            <p role="note">
              <strong>Partial forecast (FAQ):</strong> UK API publishes ~48h ahead, so incomplete
              days are calculated from currently available 30-minute slots.
            </p>
          )}

          {energyMixQuery.data.days.length === 0 ? (
            <p>No daily forecast data available.</p>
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
