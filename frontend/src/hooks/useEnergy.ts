import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { apiFetch } from '../api/client';
import type { ChargingWindowResult, ThreeDayEnergyReport } from '../types/api';

export function useEnergyMix() {
  return useQuery<ThreeDayEnergyReport>({
    queryKey: ['energyMix'],
    queryFn: () => apiFetch<ThreeDayEnergyReport>('/api/energy-mix'),
  });
}

export function useChargingWindow(hours: number) {
  return useQuery<ChargingWindowResult>({
    queryKey: ['chargingWindow', hours],
    queryFn: () => apiFetch<ChargingWindowResult>(`/api/charging-window?hours=${hours}`),
    placeholderData: keepPreviousData,
  });
}
