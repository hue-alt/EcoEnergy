import { useState } from 'react';
import { useCancelBooking } from '../hooks/useBookings';
import { useI18n } from '../i18n/useI18n';
import type { BookingData, ChargerData } from '../types/api';
import { formatGridDateTime } from '../utils/dateTime';
import { downloadTextFile, generateBookingIcs, generateBookingsCsv } from '../utils/exporters';

interface BookingListProps {
  bookings: BookingData[];
  chargers: ChargerData[];
  selectedChargerId: number | null;
}

export function BookingList({ bookings, chargers, selectedChargerId }: BookingListProps) {
  const { lang, t, translateApiError } = useI18n();
  const cancelBooking = useCancelBooking();
  const [filterMode, setFilterMode] = useState<'all' | 'selected'>('all');
  const [cancellingId, setCancellingId] = useState<number | null>(null);

  const visibleBookings =
    filterMode === 'selected' && selectedChargerId !== null
      ? bookings.filter((b) => b.chargerId === selectedChargerId)
      : bookings;

  function handleCancel(bookingId: number) {
    setCancellingId(bookingId);
    cancelBooking.mutate(bookingId, {
      onSettled: () => {
        setCancellingId(null);
      },
    });
  }

  function handleExportCsv() {
    const csv = generateBookingsCsv(visibleBookings);
    downloadTextFile('ecoenergy-bookings.csv', csv, 'text/csv;charset=utf-8');
  }

  function handleExportIcs(booking: BookingData) {
    const charger = chargers.find((item) => item.id === booking.chargerId);
    const ics = generateBookingIcs(booking, charger);
    downloadTextFile(`ecoenergy-booking-${booking.id}.ics`, ics, 'text/calendar;charset=utf-8');
  }

  return (
    <div>
      <h3>
        {t.bookings.listTitle} ({visibleBookings.length})
      </h3>

      <div>
        <button
          type="button"
          aria-pressed={filterMode === 'all'}
          onClick={() => setFilterMode('all')}
        >
          {t.bookings.filterAll}
        </button>
        <button
          type="button"
          aria-pressed={filterMode === 'selected'}
          disabled={selectedChargerId === null}
          onClick={() => setFilterMode('selected')}
        >
          {t.bookings.filterSelected}
        </button>
        <button type="button" disabled={visibleBookings.length === 0} onClick={handleExportCsv}>
          {t.bookings.exportCsv}
        </button>
      </div>

      {cancelBooking.isError && (
        <p role="alert">{translateApiError(cancelBooking.error, t.errors.genericBooking)}</p>
      )}

      {visibleBookings.length === 0 ? (
        <p>{t.bookings.noBookings}</p>
      ) : (
        <table>
          <thead>
            <tr>
              <th>{t.bookings.colCharger}</th>
              <th>{t.bookings.colDriver}</th>
              <th>{t.bookings.colStart}</th>
              <th>{t.bookings.colEnd}</th>
              <th>{t.bookings.colDuration}</th>
              <th>{t.bookings.colClean}</th>
              <th>{t.bookings.colAction}</th>
            </tr>
          </thead>
          <tbody>
            {visibleBookings.map((booking) => {
              const isRowCancelling = cancelBooking.isPending && cancellingId === booking.id;
              return (
                <tr key={booking.id}>
                  <td>
                    {booking.chargerCode} ({booking.chargerName})
                  </td>
                  <td>{booking.driverName}</td>
                  <td>{formatGridDateTime(booking.startTime, lang)}</td>
                  <td>{formatGridDateTime(booking.endTime, lang)}</td>
                  <td>{booking.durationHours}h</td>
                  <td>
                    {booking.estimatedCleanPerc !== null
                      ? `${booking.estimatedCleanPerc.toFixed(1)}%`
                      : t.bookings.naLabel}
                  </td>
                  <td>
                    <button type="button" onClick={() => handleExportIcs(booking)}>
                      {t.bookings.addToCalendarIcs}
                    </button>{' '}
                    <button
                      type="button"
                      disabled={isRowCancelling}
                      onClick={() => handleCancel(booking.id)}
                    >
                      {isRowCancelling ? t.bookings.cancelling : t.bookings.cancelBooking}
                    </button>
                  </td>
                </tr>
              );
            })}
          </tbody>
        </table>
      )}
    </div>
  );
}
