import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { ApiError, apiFetch } from '../api/client';
import type { BookingData, ChargerData, CreateBookingRequest } from '../types/api';

export function useChargers() {
  return useQuery<ChargerData[]>({
    queryKey: ['chargers'],
    queryFn: () => apiFetch<ChargerData[]>('/api/chargers'),
  });
}

export function useBookings() {
  return useQuery<BookingData[]>({
    queryKey: ['bookings'],
    queryFn: () => apiFetch<BookingData[]>('/api/bookings'),
  });
}

export function useCreateBooking() {
  const queryClient = useQueryClient();

  return useMutation<BookingData, ApiError, CreateBookingRequest>({
    mutationFn: (payload) =>
      apiFetch<BookingData>('/api/bookings', {
        method: 'POST',
        body: JSON.stringify(payload),
      }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['bookings'] }),
  });
}

export function useCancelBooking() {
  const queryClient = useQueryClient();

  return useMutation<void, ApiError, number>({
    mutationFn: (bookingId) =>
      apiFetch<void>(`/api/bookings/${bookingId}`, {
        method: 'DELETE',
      }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['bookings'] }),
  });
}
