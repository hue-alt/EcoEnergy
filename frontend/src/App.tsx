import { useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { apiFetch } from './api/client';
import type { BookingTarget } from './components/BookingForm';
import { BookingsSection } from './components/BookingsSection';
import { EnergyMixSection } from './components/EnergyMixSection';
import { OptimalWindowSection, type BookingDraft } from './components/OptimalWindowSection';
import { useI18n } from './i18n/useI18n';
import type { HealthResponse } from './types/api';
import { getTodayGridDate, isoToGridDateAndTime } from './utils/dateTime';

export function App() {
  const { lang, setLang, t } = useI18n();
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
        <h1>{t.app.title}</h1>
        <div>
          <p role="status">
            {healthQuery.isPending && t.app.connectingApi}
            {healthQuery.isSuccess &&
              `${t.app.apiStatus}: ${healthQuery.data.status} (${healthQuery.data.service})`}
            {healthQuery.isError && t.app.apiOffline}
          </p>

          <div role="group" aria-label={t.app.languageLabel}>
            <button type="button" aria-pressed={lang === 'pl'} onClick={() => setLang('pl')}>
              PL
            </button>
            <button type="button" aria-pressed={lang === 'en'} onClick={() => setLang('en')}>
              EN
            </button>
          </div>
        </div>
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
