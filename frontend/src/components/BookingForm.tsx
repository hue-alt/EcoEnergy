import { useState, type FormEvent } from 'react';
import { ApiError } from '../api/client';
import { useCreateBooking } from '../hooks/useBookings';
import type { BookingData, ChargerData } from '../types/api';
import {
  formatGridDateTime,
  getTodayGridDate,
  gridDateTimeToIso,
  HALF_HOUR_SLOTS,
} from '../utils/dateTime';

const DURATION_OPTIONS = [1, 2, 3, 4, 5, 6] as const;

export interface BookingTarget {
  date: string;
  time: string;
  durationHours: number;
}

interface BookingFormProps {
  chargers: ChargerData[];
  selectedChargerId: number | null;
  onSelectCharger: (chargerId: number) => void;
  target: BookingTarget;
  onChangeTarget: (nextTarget: BookingTarget) => void;
}

function getBookingErrorMessage(error: unknown): string {
  if (error instanceof ApiError) {
    switch (error.code) {
      case 'BOOKING_CONFLICT':
        return 'Selected charger is already booked during this time window. Please choose another time slot or another charger.';
      case 'BOOKING_IN_PAST':
        return 'Booking start time cannot be in the past.';
      case 'INVALID_START_TIME':
        return 'Booking start time must align with 30-minute intervals (:00 or :30).';
      case 'CHARGER_NOT_FOUND':
        return 'Selected charger does not exist.';
      default:
        return `${error.code}: ${error.message}`;
    }
  }
  if (error instanceof Error) {
    return error.message;
  }
  return 'Failed to create booking.';
}

export function BookingForm({
  chargers,
  selectedChargerId,
  onSelectCharger,
  target,
  onChangeTarget,
}: BookingFormProps) {
  const createBooking = useCreateBooking();
  const [driverName, setDriverName] = useState<string>('');
  const [localError, setLocalError] = useState<string | null>(null);
  const [errorSignature, setErrorSignature] = useState<string | null>(null);
  const [lastCreated, setLastCreated] = useState<BookingData | null>(null);

  const currentSignature = `${selectedChargerId ?? 'none'}|${target.date}|${target.time}|${target.durationHours}|${driverName}`;

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setLocalError(null);
    setErrorSignature(null);
    setLastCreated(null);

    if (selectedChargerId === null) {
      setLocalError('Please select a charger first.');
      setErrorSignature(currentSignature);
      return;
    }
    const trimmedDriver = driverName.trim();
    if (!trimmedDriver) {
      setLocalError('Driver name is required.');
      setErrorSignature(currentSignature);
      return;
    }
    if (!target.date) {
      setLocalError('Start date is required.');
      setErrorSignature(currentSignature);
      return;
    }

    const startTimeIso = gridDateTimeToIso(target.date, target.time);
    createBooking.mutate(
      {
        chargerId: selectedChargerId,
        driverName: trimmedDriver,
        startTime: startTimeIso,
        durationHours: target.durationHours,
      },
      {
        onSuccess: (created) => {
          setLastCreated(created);
        },
        onError: () => {
          setErrorSignature(currentSignature);
        },
      },
    );
  }

  const showError = errorSignature === currentSignature;
  const errorMessage = !showError
    ? null
    : (localError ?? (createBooking.isError ? getBookingErrorMessage(createBooking.error) : null));

  return (
    <div>
      <h3>New Booking (Europe/London)</h3>

      <form onSubmit={handleSubmit}>
        <div>
          <label htmlFor="booking-charger">Charger: </label>
          <select
            id="booking-charger"
            value={selectedChargerId ?? ''}
            onChange={(e) => onSelectCharger(Number(e.target.value))}
            disabled={chargers.length === 0}
          >
            {chargers.map((charger) => (
              <option key={charger.id} value={charger.id}>
                {charger.code} — {charger.name} ({charger.powerKw} kW)
              </option>
            ))}
          </select>
        </div>

        <div>
          <label htmlFor="booking-driver">Driver name: </label>
          <input
            id="booking-driver"
            type="text"
            maxLength={100}
            value={driverName}
            onChange={(e) => setDriverName(e.target.value)}
            placeholder="e.g. Anna Nowak"
          />
        </div>

        <div>
          <label htmlFor="booking-date">Start date (UK): </label>
          <input
            id="booking-date"
            type="date"
            min={getTodayGridDate()}
            value={target.date}
            onChange={(e) => onChangeTarget({ ...target, date: e.target.value })}
          />
        </div>

        <div>
          <label htmlFor="booking-time">Start time (UK, 30-min grid): </label>
          <select
            id="booking-time"
            value={target.time}
            onChange={(e) => onChangeTarget({ ...target, time: e.target.value })}
          >
            {HALF_HOUR_SLOTS.map((slot) => (
              <option key={slot} value={slot}>
                {slot}
              </option>
            ))}
          </select>
        </div>

        <div>
          <label htmlFor="booking-duration">Duration (hours): </label>
          <select
            id="booking-duration"
            value={target.durationHours}
            onChange={(e) =>
              onChangeTarget({ ...target, durationHours: Number(e.target.value) })
            }
          >
            {DURATION_OPTIONS.map((option) => (
              <option key={option} value={option}>
                {option}h
              </option>
            ))}
          </select>
        </div>

        {errorMessage && <p role="alert">{errorMessage}</p>}

        {lastCreated && (
          <p role="status">
            Booking #{lastCreated.id} created for {lastCreated.chargerCode}:{' '}
            {formatGridDateTime(lastCreated.startTime)} to {formatGridDateTime(lastCreated.endTime)}
          </p>
        )}

        <button type="submit" disabled={createBooking.isPending || selectedChargerId === null}>
          {createBooking.isPending ? 'Saving booking...' : 'Book charger'}
        </button>
      </form>
    </div>
  );
}
