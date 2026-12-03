import { useI18n } from '../i18n/useI18n';
import type { BookingData, ChargerData } from '../types/api';
import { buildDayGridRows } from '../utils/calendar';
import { formatGridTime, getTodayGridDate, shiftCalendarDate } from '../utils/dateTime';

interface BookingsCalendarProps {
  selectedDate: string;
  onChangeDate: (nextDate: string) => void;
  chargers: ChargerData[];
  bookings: BookingData[];
  onPickFreeSlot: (chargerId: number, date: string, time: string) => void;
}

export function BookingsCalendar({
  selectedDate,
  onChangeDate,
  chargers,
  bookings,
  onPickFreeSlot,
}: BookingsCalendarProps) {
  const { t } = useI18n();
  const today = getTodayGridDate();
  const tomorrow = shiftCalendarDate(today, 1);
  const dayAfter = shiftCalendarDate(today, 2);
  const rows = buildDayGridRows(selectedDate, chargers, bookings);

  return (
    <div>
      <h3>
        {t.bookings.calendarTitle} ({selectedDate}, Europe/London)
      </h3>

      <div>
        <button
          type="button"
          onClick={() => onChangeDate(shiftCalendarDate(selectedDate, -1))}
        >
          {t.bookings.prevDay}
        </button>
        <button type="button" onClick={() => onChangeDate(today)}>
          {t.bookings.today}
        </button>
        <button type="button" onClick={() => onChangeDate(tomorrow)}>
          {t.bookings.tomorrow}
        </button>
        <button type="button" onClick={() => onChangeDate(dayAfter)}>
          {t.bookings.dayAfter}
        </button>
        <button
          type="button"
          onClick={() => onChangeDate(shiftCalendarDate(selectedDate, 1))}
        >
          {t.bookings.nextDay}
        </button>

        <label htmlFor="calendar-date-picker"> {t.bookings.jumpToDate} </label>
        <input
          id="calendar-date-picker"
          type="date"
          value={selectedDate}
          onChange={(e) => {
            if (e.target.value) {
              onChangeDate(e.target.value);
            }
          }}
        />
      </div>

      {chargers.length === 0 ? (
        <p>{t.bookings.noChargersCalendar}</p>
      ) : (
        <table>
          <thead>
            <tr>
              <th>{t.bookings.timeColumn}</th>
              {chargers.map((charger) => (
                <th key={charger.id}>
                  {charger.code} ({charger.powerKw} kW)
                </th>
              ))}
            </tr>
          </thead>
          <tbody>
            {rows.map((row) => (
              <tr key={row.slotLabel}>
                <td>{row.slotLabel}</td>
                {row.cells.map((cell, columnIndex) => {
                  const charger = chargers[columnIndex];
                  if (cell.kind === 'covered') {
                    return null;
                  }
                  if (cell.kind === 'booking') {
                    const { booking, spanSlots, clampedStartIso, clampedEndIso } = cell.block;
                    const cleanText =
                      booking.estimatedCleanPerc !== null
                        ? `${booking.estimatedCleanPerc.toFixed(1)}% ${t.bookings.cleanSuffix}`
                        : t.bookings.naLabel;
                    return (
                      <td key={charger.id} rowSpan={spanSlots}>
                        <strong>{booking.driverName}</strong> ({formatGridTime(clampedStartIso)}–
                        {formatGridTime(clampedEndIso)}, {booking.durationHours}h, {cleanText})
                      </td>
                    );
                  }
                  return (
                    <td key={charger.id}>
                      <button
                        type="button"
                        onClick={() => onPickFreeSlot(charger.id, selectedDate, row.slotLabel)}
                      >
                        {t.bookings.freeSlot} ({row.slotLabel})
                      </button>
                    </td>
                  );
                })}
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </div>
  );
}
