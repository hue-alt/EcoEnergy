import { useState } from 'react';
import { useBookings, useChargers } from '../hooks/useBookings';
import { useI18n } from '../i18n/useI18n';
import { BookingForm, type BookingTarget } from './BookingForm';
import { BookingList } from './BookingList';
import { BookingsCalendar } from './BookingsCalendar';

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

  function handleSelectCalendarDate(nextDate: string) {
    onChangeCalendarDate(nextDate);
    onChangeBookingTarget({
      ...bookingTarget,
      date: nextDate,
    });
  }

  return (
    <section className="events">
      <h2>{t.bookings.heading}</h2>

      {(chargersQuery.isPending || bookingsQuery.isPending) && (
        <p role="status">{t.bookings.loading}</p>
      )}

      {chargersQuery.isError && (
        <p role="alert" className="alert">
          {t.bookings.chargersErrorPrefix}{' '}
          {translateApiError(chargersQuery.error, t.errors.genericBooking)}
        </p>
      )}

      {bookingsQuery.isError && (
        <p role="alert" className="alert">
          {t.bookings.bookingsErrorPrefix}{' '}
          {translateApiError(bookingsQuery.error, t.errors.genericBooking)}
        </p>
      )}

      {chargersQuery.data && bookingsQuery.data && (
        <div className="booking">
          <div className="hall">
            <BookingsCalendar
              selectedDate={calendarDate}
              onSelectDate={handleSelectCalendarDate}
              chargers={chargersQuery.data}
              bookings={bookingsQuery.data}
              selectedChargerId={effectiveChargerId}
              onSelectCharger={setSelectedChargerId}
            />
          </div>

          <div className="summary">
            <BookingForm
              chargers={chargersQuery.data}
              selectedChargerId={effectiveChargerId}
              target={bookingTarget}
              onChangeTarget={onChangeBookingTarget}
            />

            <BookingList
              bookings={bookingsQuery.data}
              chargers={chargersQuery.data}
              selectedChargerId={effectiveChargerId}
            />
          </div>
        </div>
      )}
    </section>
  );
}
