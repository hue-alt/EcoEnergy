import { useState, type FormEvent } from 'react';
import { useCreateBooking } from '../hooks/useBookings';
import { useI18n } from '../i18n/useI18n';
import type { BookingData, ChargerData } from '../types/api';
import {
  formatGridDateTime,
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
  target: BookingTarget;
  onChangeTarget: (nextTarget: BookingTarget) => void;
}

export function BookingForm({
  chargers,
  selectedChargerId,
  target,
  onChangeTarget,
}: BookingFormProps) {
  const { lang, t, translateApiError } = useI18n();
  const createBooking = useCreateBooking();
  const [driverName, setDriverName] = useState<string>('');
  const [localError, setLocalError] = useState<string | null>(null);
  const [errorSignature, setErrorSignature] = useState<string | null>(null);
  const [lastCreated, setLastCreated] = useState<BookingData | null>(null);

  const selectedCharger = chargers.find((charger) => charger.id === selectedChargerId) ?? null;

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
    <form className="form" onSubmit={handleSubmit}>
      <div className="section-bar">
        <h3>{t.bookings.formTitle}</h3>
        <span className="summary-date">
          {t.bookings.dateLabel} <strong>{target.date}</strong>
        </span>
      </div>

      <p className="summary-date">
        {t.bookings.chargerLabel}{' '}
        <strong>
          {selectedCharger ? `${selectedCharger.code} — ${selectedCharger.name}` : t.bookings.noChargers}
        </strong>
      </p>

      <div className="field">
        <label htmlFor="booking-driver">{t.bookings.driverLabel}</label>
        <input
          id="booking-driver"
          className="input"
          type="text"
          maxLength={100}
          value={driverName}
          onChange={(e) => setDriverName(e.target.value)}
        />
      </div>

      <div className="field-row">
        <div className="field">
          <label htmlFor="booking-time">{t.bookings.timeLabel}</label>
          <select
            id="booking-time"
            className="input"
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

        <div className="field">
          <label htmlFor="booking-duration">{t.bookings.durationLabel}</label>
          <select
            id="booking-duration"
            className="input"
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
      </div>

      {errorMessage && <p role="alert" className="alert">{errorMessage}</p>}

      {lastCreated && (
        <p role="status" className="notice">
          {t.bookings.createdPrefix} #{lastCreated.id}: {formatGridDateTime(lastCreated.startTime, lang)}{' '}
          {t.bookings.createdTo} {formatGridDateTime(lastCreated.endTime, lang)}
        </p>
      )}

      <button type="submit" className="button" disabled={createBooking.isPending || selectedChargerId === null}>
        {createBooking.isPending ? t.bookings.savingBooking : t.bookings.saveBooking}
      </button>
    </form>
  );
}
