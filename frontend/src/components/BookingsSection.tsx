import { useState } from 'react';
import { ApiError } from '../api/client';
import { useBookings, useChargers } from '../hooks/useBookings';
import { BookingForm, type BookingTarget } from './BookingForm';
import { BookingList } from './BookingList';
import { BookingsCalendar } from './BookingsCalendar';
import { ChargerSelector } from './ChargerSelector';

interface BookingsSectionProps {
  bookingTarget: BookingTarget;
  onChangeBookingTarget: (nextTarget: BookingTarget) => void;
  calendarDate: string;
  onChangeCalendarDate: (nextDate: string) => void;
}

function getLoadErrorText(error: unknown): string {
  if (error instanceof ApiError) {
    return `${error.code}: ${error.message}`;
  }
  if (error instanceof Error) {
    return error.message;
  }
  return 'Failed to load charger booking data.';
}

export function BookingsSection({
  bookingTarget,
  onChangeBookingTarget,
  calendarDate,
  onChangeCalendarDate,
}: BookingsSectionProps) {
  const chargersQuery = useChargers();
  const bookingsQuery = useBookings();
  const [selectedChargerId, setSelectedChargerId] = useState<number | null>(null);

  const effectiveChargerId = selectedChargerId ?? chargersQuery.data?.[0]?.id ?? null;

  function handlePickFreeSlot(chargerId: number, date: string, time: string) {
    setSelectedChargerId(chargerId);
    onChangeBookingTarget({
      date,
      time,
      durationHours: bookingTarget.durationHours,
    });
  }

  return (
    <section>
      <h2>3. Charger Bookings &amp; Calendar</h2>

      {(chargersQuery.isPending || bookingsQuery.isPending) && (
        <p role="status">Loading chargers and bookings...</p>
      )}

      {chargersQuery.isError && (
        <p role="alert">Chargers error: {getLoadErrorText(chargersQuery.error)}</p>
      )}

      {bookingsQuery.isError && (
        <p role="alert">Bookings error: {getLoadErrorText(bookingsQuery.error)}</p>
      )}

      {chargersQuery.data && bookingsQuery.data && (
        <div>
          <ChargerSelector
            chargers={chargersQuery.data}
            selectedChargerId={effectiveChargerId}
            onSelectCharger={setSelectedChargerId}
          />

          <BookingForm
            chargers={chargersQuery.data}
            selectedChargerId={effectiveChargerId}
            onSelectCharger={setSelectedChargerId}
            target={bookingTarget}
            onChangeTarget={onChangeBookingTarget}
          />

          <BookingsCalendar
            selectedDate={calendarDate}
            onChangeDate={onChangeCalendarDate}
            chargers={chargersQuery.data}
            bookings={bookingsQuery.data}
            onPickFreeSlot={handlePickFreeSlot}
          />

          <BookingList bookings={bookingsQuery.data} selectedChargerId={effectiveChargerId} />
        </div>
      )}
    </section>
  );
}
