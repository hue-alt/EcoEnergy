import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { renderWithProviders } from '../test/testUtils';
import type { ChargerData } from '../types/api';
import { BookingForm, type BookingTarget } from './BookingForm';

const CHARGERS: ChargerData[] = [
  {
    id: 1,
    code: 'LON-SOHO-01',
    name: 'London Soho Ultra',
    location: 'London',
    powerKw: 150,
    connectorType: 'CCS',
  },
];

const INITIAL_TARGET: BookingTarget = {
  date: '2026-12-04',
  time: '12:00',
  durationHours: 2,
};

afterEach(() => {
  vi.unstubAllGlobals();
});

describe('BookingForm', () => {
  it('displays clear localized message on 409 BOOKING_CONFLICT and clears on input change', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue(
        new Response(
          JSON.stringify({
            status: 409,
            code: 'BOOKING_CONFLICT',
            message: 'Charger is already booked for the selected time window',
            timestamp: '2026-12-03T10:00:00Z',
          }),
          {
            status: 409,
            headers: { 'Content-Type': 'application/json' },
          },
        ),
      ),
    );

    const user = userEvent.setup();
    renderWithProviders(
      <BookingForm
        chargers={CHARGERS}
        selectedChargerId={1}
        onSelectCharger={vi.fn()}
        target={INITIAL_TARGET}
        onChangeTarget={vi.fn()}
      />,
      'pl',
    );

    await user.type(screen.getByLabelText(/Kierowca:/), 'Anna Nowak');
    await user.click(screen.getByRole('button', { name: 'Zarezerwuj ładowarkę' }));

    const alert = await screen.findByRole('alert');
    expect(alert).toHaveTextContent(
      'Wybrana ładowarka jest już zarezerwowana w tym przedziale godzinowym',
    );

    await user.type(screen.getByLabelText(/Kierowca:/), ' 2');
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  });

  it('renders English error message for 409 BOOKING_CONFLICT when language is EN', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue(
        new Response(
          JSON.stringify({
            status: 409,
            code: 'BOOKING_CONFLICT',
            message: 'Overlap',
            timestamp: '2026-12-03T10:00:00Z',
          }),
          {
            status: 409,
            headers: { 'Content-Type': 'application/json' },
          },
        ),
      ),
    );

    const user = userEvent.setup();
    renderWithProviders(
      <BookingForm
        chargers={CHARGERS}
        selectedChargerId={1}
        onSelectCharger={vi.fn()}
        target={INITIAL_TARGET}
        onChangeTarget={vi.fn()}
      />,
      'en',
    );

    await user.type(screen.getByLabelText(/Driver name:/), 'John Doe');
    await user.click(screen.getByRole('button', { name: 'Book charger' }));

    const alert = await screen.findByRole('alert');
    expect(alert).toHaveTextContent('Selected charger is already booked during this time window');
  });
});
