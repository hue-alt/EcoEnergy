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
    <div className="booking-list">
      <div className="section-bar">
        <h3>
          {t.bookings.listTitle} ({visibleBookings.length})
        </h3>

        <div className="filters">
          <button
            type="button"
            className="filter-button"
            aria-pressed={filterMode === 'all'}
            onClick={() => setFilterMode('all')}
          >
            {t.bookings.filterAll}
          </button>
          <button
            type="button"
            className="filter-button"
            aria-pressed={filterMode === 'selected'}
            disabled={selectedChargerId === null}
            onClick={() => setFilterMode('selected')}
          >
            {t.bookings.filterSelected}
          </button>
          <button
            type="button"
            className="button-outline"
            disabled={visibleBookings.length === 0}
            onClick={handleExportCsv}
          >
            {t.bookings.exportCsv}
          </button>
        </div>
      </div>

      {cancelBooking.isError && (
        <p role="alert" className="alert">
          {translateApiError(cancelBooking.error, t.errors.genericBooking)}
        </p>
      )}

      {visibleBookings.length === 0 ? (
        <p>{t.bookings.noBookings}</p>
      ) : (
        <ul className="seat-list">
          {visibleBookings.map((booking) => {
            const isRowCancelling = cancelBooking.isPending && cancellingId === booking.id;
            return (
              <li key={booking.id}>
                <span>
                  <strong>{booking.chargerCode}</strong> · {booking.driverName} ·{' '}
                  {formatGridDateTime(booking.startTime, lang)} ({booking.durationHours}h)
                </span>
                <span className="filters">
                  <button
                    type="button"
                    className="filter-button"
                    onClick={() => handleExportIcs(booking)}
                  >
                    .ics
                  </button>
                  <button
                    type="button"
                    className="button-danger"
                    disabled={isRowCancelling}
                    onClick={() => handleCancel(booking.id)}
                  >
                    {isRowCancelling ? t.bookings.cancelling : t.bookings.cancelBooking}
                  </button>
                </span>
              </li>
            );
          })}
        </ul>
      )}
    </div>
  );
}
