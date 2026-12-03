import { useState } from 'react';
import { useCancelBooking } from '../hooks/useBookings';
import type { BookingData } from '../types/api';
import { formatGridDateTime } from '../utils/dateTime';

interface BookingListProps {
  bookings: BookingData[];
  selectedChargerId: number | null;
}

export function BookingList({ bookings, selectedChargerId }: BookingListProps) {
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

  return (
    <div>
      <h3>Active Bookings ({visibleBookings.length})</h3>

      <div>
        <button
          type="button"
          aria-pressed={filterMode === 'all'}
          onClick={() => setFilterMode('all')}
        >
          All chargers
        </button>
        <button
          type="button"
          aria-pressed={filterMode === 'selected'}
          disabled={selectedChargerId === null}
          onClick={() => setFilterMode('selected')}
        >
          Selected charger only
        </button>
      </div>

      {cancelBooking.isError && (
        <p role="alert">
          {cancelBooking.error.code}: {cancelBooking.error.message}
        </p>
      )}

      {visibleBookings.length === 0 ? (
        <p>No active bookings found.</p>
      ) : (
        <table>
          <thead>
            <tr>
              <th>Charger</th>
              <th>Driver</th>
              <th>Start (UK)</th>
              <th>End (UK)</th>
              <th>Duration</th>
              <th>Estimated clean</th>
              <th>Action</th>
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
                  <td>{formatGridDateTime(booking.startTime)}</td>
                  <td>{formatGridDateTime(booking.endTime)}</td>
                  <td>{booking.durationHours}h</td>
                  <td>
                    {booking.estimatedCleanPerc !== null
                      ? `${booking.estimatedCleanPerc.toFixed(1)}%`
                      : 'N/A'}
                  </td>
                  <td>
                    <button
                      type="button"
                      disabled={isRowCancelling}
                      onClick={() => handleCancel(booking.id)}
                    >
                      {isRowCancelling ? 'Cancelling...' : 'Cancel booking'}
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
