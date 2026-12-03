import { useState } from 'react';
import type { BookingTarget } from './components/BookingForm';
import { BookingsSection } from './components/BookingsSection';
import { EnergyMixSection } from './components/EnergyMixSection';
import { OptimalWindowSection, type BookingDraft } from './components/OptimalWindowSection';
import { useTheme } from './hooks/useTheme';
import { useI18n } from './i18n/useI18n';
import { getTodayGridDate, isoToGridDateAndTime } from './utils/dateTime';

export function App() {
  const { lang, setLang, t } = useI18n();
  const { theme, toggleTheme } = useTheme();
  const [calendarDate, setCalendarDate] = useState<string>(getTodayGridDate);
  const [bookingTarget, setBookingTarget] = useState<BookingTarget>(() => ({
    date: getTodayGridDate(),
    time: '12:00',
    durationHours: 2,
  }));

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
      <header className="header">
        <div className="logo">{t.app.title}</div>
        <div className="actions">
          <button type="button" className="filter-button" onClick={toggleTheme}>
            {theme === 'dark' ? 'Light' : 'Dark'}
          </button>

          <div className="filters" role="group" aria-label={t.app.languageLabel}>
            <button
              type="button"
              className="filter-button"
              aria-pressed={lang === 'pl'}
              onClick={() => setLang('pl')}
            >
              PL
            </button>
            <button
              type="button"
              className="filter-button"
              aria-pressed={lang === 'en'}
              onClick={() => setLang('en')}
            >
              EN
            </button>
          </div>
        </div>
      </header>

      <main className="home">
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
