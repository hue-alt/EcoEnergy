import { useState } from 'react';
import { useI18n } from '../i18n/useI18n';
import type { BookingData, ChargerData } from '../types/api';
import {
  buildMonthCalendarCells,
  computeDayBookingBlock,
  getGridDayBoundsMs,
} from '../utils/calendar';
import { formatGridTime } from '../utils/dateTime';

interface BookingsCalendarProps {
  selectedDate: string;
  onSelectDate: (nextDate: string) => void;
  chargers: ChargerData[];
  bookings: BookingData[];
  selectedChargerId: number | null;
  onSelectCharger: (chargerId: number) => void;
}

function parseYearMonth(dateStr: string): { year: number; monthIndex: number } {
  const [y, m] = dateStr.split('-').map(Number);
  return {
    year: Number.isFinite(y) ? y : 2026,
    monthIndex: Number.isFinite(m) ? m - 1 : 0,
  };
}

export function BookingsCalendar({
  selectedDate,
  onSelectDate,
  chargers,
  bookings,
  selectedChargerId,
  onSelectCharger,
}: BookingsCalendarProps) {
  const { lang, t } = useI18n();
  const initial = parseYearMonth(selectedDate);
  const [viewMonth, setViewMonth] = useState<{ year: number; monthIndex: number }>(initial);

  function shiftMonth(delta: number) {
    const d = new Date(Date.UTC(viewMonth.year, viewMonth.monthIndex + delta, 1));
    setViewMonth({ year: d.getUTCFullYear(), monthIndex: d.getUTCMonth() });
  }

  const monthTitle = new Intl.DateTimeFormat(lang === 'pl' ? 'pl-PL' : 'en-GB', {
    month: 'long',
    year: 'numeric',
    timeZone: 'UTC',
  }).format(new Date(Date.UTC(viewMonth.year, viewMonth.monthIndex, 1)));

  const { leadingEmpty, days } = buildMonthCalendarCells(
    viewMonth.year,
    viewMonth.monthIndex,
    bookings,
    selectedChargerId,
  );

  const { dayStartMs, dayEndMs } = getGridDayBoundsMs(selectedDate);
  const dayBlocks = bookings
    .filter((b) => selectedChargerId === null || b.chargerId === selectedChargerId)
    .map((b) => computeDayBookingBlock(b, dayStartMs, dayEndMs))
    .filter((block) => block !== null);

  return (
    <div className="cal-layout">
      <div>
        <div className="cal-header">
          <button type="button" className="filter-button" onClick={() => shiftMonth(-1)}>
            &lt;
          </button>
          <h3>{monthTitle}</h3>
          <button type="button" className="filter-button" onClick={() => shiftMonth(1)}>
            &gt;
          </button>
        </div>

        <div className="cal-month-grid">
          {t.bookings.weekdays.map((dayName) => (
            <div key={dayName} className="cal-weekday">
              {dayName}
            </div>
          ))}

          {Array.from({ length: leadingEmpty }, (_, idx) => (
            <div key={`empty-${idx}`} />
          ))}

          {days.map((day) => {
            const isSelected = day.dateStr === selectedDate;
            const hasBookings = day.bookingsCount > 0;
            return (
              <button
                key={day.dateStr}
                type="button"
                className={hasBookings ? 'cal-day cal-day-has-bookings' : 'cal-day'}
                aria-pressed={isSelected}
                onClick={() => onSelectDate(day.dateStr)}
              >
                {day.dayNumber}
              </button>
            );
          })}
        </div>

        <div className="cal-day-details">
          <p>
            <strong>
              {t.bookings.dayBookingsTitle} {selectedDate}
            </strong>
          </p>
          {dayBlocks.length === 0 ? (
            <p>{t.bookings.freeAllDay}</p>
          ) : (
            <ul className="seat-list">
              {dayBlocks.map((block) => (
                <li key={block.booking.id} className="cal-booked">
                  <span>
                    {formatGridTime(block.clampedStartIso)}–{formatGridTime(block.clampedEndIso)} ·{' '}
                    {block.booking.chargerCode}
                  </span>
                  <span>
                    {block.booking.driverName} ({block.booking.durationHours}h)
                  </span>
                </li>
              ))}
            </ul>
          )}
        </div>
      </div>

      <div>
        <h3>{t.bookings.chargersTitle}</h3>
        {chargers.length === 0 ? (
          <p>{t.bookings.noChargers}</p>
        ) : (
          <div className="charger-stack" role="group" aria-label={t.bookings.chargersGroupLabel}>
            {chargers.map((charger) => (
              <button
                key={charger.id}
                type="button"
                className="charger-item"
                aria-pressed={charger.id === selectedChargerId}
                onClick={() => onSelectCharger(charger.id)}
              >
                <div>
                  <strong>{charger.code}</strong>
                </div>
                <div>{charger.name}</div>
                <div className="charger-meta">
                  {charger.powerKw} kW · {charger.connectorType}
                </div>
              </button>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
