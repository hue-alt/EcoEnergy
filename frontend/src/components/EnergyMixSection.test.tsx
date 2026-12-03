import { screen } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { renderWithProviders } from '../test/testUtils';
import type { ThreeDayEnergyReport } from '../types/api';
import { EnergyMixSection } from './EnergyMixSection';

const SAMPLE_MIX: ThreeDayEnergyReport = {
  days: [
    {
      currentdate: '2026-12-03',
      averageshares: {
        WIND: 25,
        SOLAR: 5,
        NUCLEAR: 15,
        HYDRO: 2,
        BIOMASS: 3,
        GAS: 40,
        COAL: 0,
        IMPORTS: 8,
        OTHER: 2,
      },
      cleanenergypercentage: 50,
      slotscount: 48,
      complete: true,
    },
    {
      currentdate: '2026-12-04',
      averageshares: {
        WIND: 45,
        SOLAR: 10,
        NUCLEAR: 15,
        HYDRO: 2,
        BIOMASS: 4,
        GAS: 18,
        COAL: 0,
        IMPORTS: 5,
        OTHER: 1,
      },
      cleanenergypercentage: 76,
      slotscount: 48,
      complete: true,
    },
    {
      currentdate: '2026-12-05',
      averageshares: {
        WIND: 30,
        SOLAR: 5,
        NUCLEAR: 15,
        HYDRO: 1,
        BIOMASS: 3,
        GAS: 36,
        COAL: 0,
        IMPORTS: 9,
        OTHER: 1,
      },
      cleanenergypercentage: 54,
      slotscount: 20,
      complete: false,
    },
  ],
  cleanestday: '2026-12-04',
  partialdata: true,
  data: true,
};

afterEach(() => {
  vi.unstubAllGlobals();
});

describe('EnergyMixSection', () => {
  it('highlights the cleanest day and renders partial forecast and stale cache banners', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue(
        new Response(JSON.stringify(SAMPLE_MIX), {
          status: 200,
          headers: { 'Content-Type': 'application/json' },
        }),
      ),
    );

    renderWithProviders(<EnergyMixSection />, 'pl');

    const cleanestHeading = await screen.findByRole('heading', {
      name: /2026-12-04.*Najczystszy dzień na ładowanie/,
    });
    expect(cleanestHeading).toBeInTheDocument();
    expect(screen.getByText(/Tryb awaryjny \(cache\):/)).toBeInTheDocument();
    expect(screen.getByText(/Prognoza częściowa \(FAQ\):/)).toBeInTheDocument();
    expect(screen.getByText(/20\/48/)).toBeInTheDocument();
  });

  it('renders localized 503 forecast unavailable alert when backend returns 503', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue(
        new Response(
          JSON.stringify({
            status: 503,
            code: 'FORECAST_UNAVAILABLE',
            message: 'Upstream API down',
            timestamp: '2026-12-03T10:00:00Z',
          }),
          {
            status: 503,
            headers: { 'Content-Type': 'application/json' },
          },
        ),
      ),
    );

    renderWithProviders(<EnergyMixSection />, 'en');

    const alert = await screen.findByRole('alert');
    expect(alert).toHaveTextContent('FORECAST_UNAVAILABLE');
  });
});
