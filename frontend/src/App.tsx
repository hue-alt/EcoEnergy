import { useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { apiFetch } from './api/client';
import { EnergyMixSection } from './components/EnergyMixSection';
import { OptimalWindowSection, type BookingDraft } from './components/OptimalWindowSection';
import type { HealthResponse } from './types/api';
import { formatGridDateTime } from './utils/dateTime';

export function App() {
  const [suggestedDraft, setSuggestedDraft] = useState<BookingDraft | null>(null);
  const healthQuery = useQuery({
    queryKey: ['health'],
    queryFn: () => apiFetch<HealthResponse>('/api/health'),
    retry: 0,
  });

  return (
    <div>
      <header>
        <h1>EcoEnergy — UK Green EV Charging Planner</h1>
        <p role="status">
          {healthQuery.isPending && 'Connecting to API...'}
          {healthQuery.isSuccess && `API: ${healthQuery.data.status} (${healthQuery.data.service})`}
          {healthQuery.isError && 'API offline'}
        </p>
      </header>

      <main>
        <EnergyMixSection />

        <OptimalWindowSection onUseWindow={setSuggestedDraft} />

        <section>
          <h2>3. Charger Bookings &amp; Calendar</h2>
          {suggestedDraft ? (
            <p role="status">
              Selected draft for Lab 9 booking form: {formatGridDateTime(suggestedDraft.startTime)}{' '}
              ({suggestedDraft.durationHours}h)
            </p>
          ) : (
            <p>Lab 9 module placeholder.</p>
          )}
        </section>
      </main>
    </div>
  );
}

export default App;
