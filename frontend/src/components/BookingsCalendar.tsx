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
  const today = getTodayGridDate();
  const tomorrow = shiftCalendarDate(today, 1);
  const dayAfter = shiftCalendarDate(today, 2);
  const rows = buildDayGridRows(selectedDate, chargers, bookings);

  return (
    <div>
      <h3>Bookings Calendar ({selectedDate}, Europe/London)</h3>

      <div>
        <button
          type="button"
          onClick={() => onChangeDate(shiftCalendarDate(selectedDate, -1))}
        >
          &lt; Previous day
        </button>
        <button type="button" onClick={() => onChangeDate(today)}>
          Today
        </button>
        <button type="button" onClick={() => onChangeDate(tomorrow)}>
          Tomorrow
        </button>
        <button type="button" onClick={() => onChangeDate(dayAfter)}>
          Day after
        </button>
        <button
          type="button"
          onClick={() => onChangeDate(shiftCalendarDate(selectedDate, 1))}
        >
          Next day &gt;
        </button>

        <label htmlFor="calendar-date-picker"> Jump to date: </label>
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
        <p>No chargers to display on calendar.</p>
      ) : (
        <table>
          <thead>
            <tr>
              <th>Time (UK)</th>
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
                        ? `${booking.estimatedCleanPerc.toFixed(1)}% clean`
                        : 'N/A';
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
                        Free ({row.slotLabel})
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
