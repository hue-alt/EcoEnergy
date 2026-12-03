import { useState, type FormEvent } from 'react';
import { useCreateBooking } from '../hooks/useBookings';
import { useI18n } from '../i18n/useI18n';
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

export function BookingForm({
  chargers,
  selectedChargerId,
  onSelectCharger,
  target,
  onChangeTarget,
}: BookingFormProps) {
  const { lang, t, translateApiError } = useI18n();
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
      setLocalError(t.bookings.selectChargerFirst);
      setErrorSignature(currentSignature);
      return;
    }
    const trimmedDriver = driverName.trim();
    if (!trimmedDriver) {
      setLocalError(t.bookings.driverRequired);
      setErrorSignature(currentSignature);
      return;
    }
    if (!target.date) {
      setLocalError(t.bookings.dateRequired);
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
    : (localError ??
      (createBooking.isError
        ? translateApiError(createBooking.error, t.errors.genericBooking)
        : null));

  return (
    <div>
      <h3>{t.bookings.formTitle}</h3>

      <form onSubmit={handleSubmit}>
        <div>
          <label htmlFor="booking-charger">{t.bookings.chargerLabel} </label>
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
          <label htmlFor="booking-driver">{t.bookings.driverLabel} </label>
          <input
            id="booking-driver"
            type="text"
            maxLength={100}
            value={driverName}
            onChange={(e) => setDriverName(e.target.value)}
            placeholder={t.bookings.driverPlaceholder}
          />
        </div>

        <div>
          <label htmlFor="booking-date">{t.bookings.dateLabel} </label>
          <input
            id="booking-date"
            type="date"
            min={getTodayGridDate()}
            value={target.date}
            onChange={(e) => onChangeTarget({ ...target, date: e.target.value })}
          />
        </div>

        <div>
          <label htmlFor="booking-time">{t.bookings.timeLabel} </label>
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
          <label htmlFor="booking-duration">{t.bookings.durationLabel} </label>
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
            {t.bookings.createdPrefix} #{lastCreated.id} {t.bookings.createdFor}{' '}
            {lastCreated.chargerCode}: {formatGridDateTime(lastCreated.startTime, lang)}{' '}
            {t.bookings.createdTo} {formatGridDateTime(lastCreated.endTime, lang)}
          </p>
        )}

        <button type="submit" disabled={createBooking.isPending || selectedChargerId === null}>
          {createBooking.isPending ? t.bookings.savingBooking : t.bookings.saveBooking}
        </button>
      </form>
    </div>
  );
}
