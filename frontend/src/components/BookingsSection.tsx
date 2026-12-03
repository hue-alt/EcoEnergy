import { useState } from 'react';
import { useBookings, useChargers } from '../hooks/useBookings';
import { useI18n } from '../i18n/useI18n';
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

export function BookingsSection({
  bookingTarget,
  onChangeBookingTarget,
  calendarDate,
  onChangeCalendarDate,
}: BookingsSectionProps) {
  const { t, translateApiError } = useI18n();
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
      <h2>{t.bookings.heading}</h2>

      {(chargersQuery.isPending || bookingsQuery.isPending) && (
        <p role="status">{t.bookings.loading}</p>
      )}

      {chargersQuery.isError && (
        <p role="alert">
          {t.bookings.chargersErrorPrefix}{' '}
          {translateApiError(chargersQuery.error, t.errors.genericBooking)}
        </p>
      )}

      {bookingsQuery.isError && (
        <p role="alert">
          {t.bookings.bookingsErrorPrefix}{' '}
          {translateApiError(bookingsQuery.error, t.errors.genericBooking)}
        </p>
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

          <BookingList
            bookings={bookingsQuery.data}
            chargers={chargersQuery.data}
            selectedChargerId={effectiveChargerId}
          />
        </div>
      )}
    </section>
  );
}
