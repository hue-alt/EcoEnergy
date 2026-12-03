import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { renderWithProviders } from '../test/testUtils';
import type { ChargingWindowResult } from '../types/api';
import { OptimalWindowSection } from './OptimalWindowSection';

afterEach(() => {
  vi.unstubAllGlobals();
});

describe('OptimalWindowSection', () => {
  it('switches charging duration 2h -> 4h, renders midnight crossing and passes selected draft', async () => {
    const window2h: ChargingWindowResult = {
      start: '2026-12-03T13:00:00Z',
      end: '2026-12-03T15:00:00Z',
      timeframe: 2,
      cleanenergypercentage: 68.5,
      partialdata: false,
    };
    const window4h: ChargingWindowResult = {
      start: '2026-12-03T22:00:00Z',
      end: '2026-12-04T02:00:00Z',
      timeframe: 4,
      cleanenergypercentage: 82.25,
      partialdata: false,
    };

    const fetchMock = vi.fn((input: RequestInfo | URL) => {
      const url = String(input);
      const payload = url.includes('hours=4') ? window4h : window2h;
      return Promise.resolve(
        new Response(JSON.stringify(payload), {
          status: 200,
          headers: { 'Content-Type': 'application/json' },
        }),
      );
    });
    vi.stubGlobal('fetch', fetchMock);

    const onUseWindow = vi.fn();
    const user = userEvent.setup();

    renderWithProviders(<OptimalWindowSection onUseWindow={onUseWindow} />, 'pl');

    await screen.findByText('68.50%');

    await user.click(screen.getByRole('button', { name: '4h' }));

    await waitFor(() => {
      expect(screen.getByText('82.25%')).toBeInTheDocument();
    });
    expect(screen.getByRole('button', { name: '4h' })).toHaveAttribute('aria-pressed', 'true');
    expect(screen.getByText(/04\.12\.2026/)).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: 'Użyj tego terminu w rezerwacji' }));
    expect(onUseWindow).toHaveBeenCalledWith({
      startTime: '2026-12-03T22:00:00Z',
      durationHours: 4,
    });
  });

  it('hides duration selector buttons when request fails', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockRejectedValue(new TypeError('NetworkError when attempting to fetch resource.')),
    );

    renderWithProviders(<OptimalWindowSection onUseWindow={vi.fn()} />, 'pl');

    await screen.findByRole('alert');
    expect(screen.queryByRole('group', { name: 'Czas ładowania w godzinach' })).not.toBeInTheDocument();
  });
});
