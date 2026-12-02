import { useQuery } from '@tanstack/react-query';
import { apiFetch } from '../api/client';
import type { ThreeDayEnergyReport } from '../types/api';

export function useEnergyMix() {
  return useQuery<ThreeDayEnergyReport>({
    queryKey: ['energyMix'],
    queryFn: () => apiFetch<ThreeDayEnergyReport>('/api/energy-mix'),
  });
}
