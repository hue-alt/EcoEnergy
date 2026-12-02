import { useQuery } from '@tanstack/react-query';
import { apiFetch } from './api/client';
import type { HealthResponse } from './types/api';

export function App() {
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
        <section>
          <h2>1. UK 3-Day Energy Mix</h2>
          <p>Lab 7 module placeholder.</p>
        </section>

        <section>
          <h2>2. Optimal Charging Window (1-6h)</h2>
          <p>Lab 8 module placeholder.</p>
        </section>

        <section>
          <h2>3. Charger Bookings &amp; Calendar</h2>
          <p>Lab 9 module placeholder.</p>
        </section>
      </main>
    </div>
  );
}

export default App;
