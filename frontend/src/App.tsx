import { useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { apiFetch } from './api/client';
import type { BookingTarget } from './components/BookingForm';
import { BookingsSection } from './components/BookingsSection';
import { EnergyMixSection } from './components/EnergyMixSection';
import { OptimalWindowSection, type BookingDraft } from './components/OptimalWindowSection';
import type { HealthResponse } from './types/api';
import { getTodayGridDate, isoToGridDateAndTime } from './utils/dateTime';

export function App() {
  const [calendarDate, setCalendarDate] = useState<string>(getTodayGridDate);
  const [bookingTarget, setBookingTarget] = useState<BookingTarget>(() => ({
    date: getTodayGridDate(),
    time: '12:00',
    durationHours: 2,
  }));

  const healthQuery = useQuery({
    queryKey: ['health'],
    queryFn: () => apiFetch<HealthResponse>('/api/health'),
    retry: 0,
  });

  function handleUseOptimalWindow(draft: BookingDraft) {
    const { date, time } = isoToGridDateAndTime(draft.startTime);
    setBookingTarget({
      date,
      time,
      durationHours: draft.durationHours,
    });
    setCalendarDate(date);
  }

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

        <OptimalWindowSection onUseWindow={handleUseOptimalWindow} />

        <BookingsSection
          bookingTarget={bookingTarget}
          onChangeBookingTarget={setBookingTarget}
          calendarDate={calendarDate}
          onChangeCalendarDate={setCalendarDate}
        />
      </main>
    </div>
  );
}

export default App;
