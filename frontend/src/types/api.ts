export type FuelType =
  | 'BIOMASS'
  | 'NUCLEAR'
  | 'HYDRO'
  | 'WIND'
  | 'SOLAR'
  | 'GAS'
  | 'COAL'
  | 'IMPORTS'
  | 'OTHER';

export interface FuelMeta {
  label: string;
  color: string;
  isClean: boolean;
}

export const FUEL_META: Record<FuelType, FuelMeta> = {
  WIND: { label: 'Wind', color: '#10b981', isClean: true },
  SOLAR: { label: 'Solar', color: '#f59e0b', isClean: true },
  NUCLEAR: { label: 'Nuclear', color: '#06b6d4', isClean: true },
  HYDRO: { label: 'Hydro', color: '#3b82f6', isClean: true },
  BIOMASS: { label: 'Biomass', color: '#84cc16', isClean: true },
  GAS: { label: 'Gas', color: '#64748b', isClean: false },
  COAL: { label: 'Coal', color: '#334155', isClean: false },
  IMPORTS: { label: 'Imports', color: '#94a3b8', isClean: false },
  OTHER: { label: 'Other', color: '#cbd5e1', isClean: false },
};

export interface HealthResponse {
  status: string;
  service: string;
  timestamp: string;
}

export interface DailyEnergyReport {
  currentdate: string;
  averageshares: Record<FuelType, number>;
  cleanenergypercentage: number;
  slotscount: number;
  complete: boolean;
}

export interface ThreeDayEnergyReport {
  days: DailyEnergyReport[];
  cleanestday: string | null;
  partialdata: boolean;
  data: boolean;
}

export interface ChargingWindowResult {
  start: string;
  end: string;
  timeframe: number;
  cleanenergypercentage: number;
  partialdata: boolean;
}

export interface ChargerData {
  id: number;
  code: string;
  name: string;
  location: string;
  powerKw: number;
  connectorType: string;
}

export type BookingStatus = 'ACTIVE' | 'CANCELLED';

export interface BookingData {
  id: number;
  chargerId: number;
  chargerCode: string;
  chargerName: string;
  driverName: string;
  startTime: string;
  endTime: string;
  durationHours: number;
  status: BookingStatus;
  estimatedCleanPerc: number | null;
  createdAt: string;
}

export interface CreateBookingRequest {
  chargerId: number;
  driverName: string;
  startTime: string;
  durationHours: number;
}

export type ErrorCode =
  | 'INVALID_CHARGING_HOURS'
  | 'FORECAST_UNAVAILABLE'
  | 'CHARGER_NOT_FOUND'
  | 'BOOKING_NOT_FOUND'
  | 'BOOKING_IN_PAST'
  | 'INVALID_START_TIME'
  | 'BOOKING_CONFLICT'
  | 'VALIDATION_ERROR'
  | 'UNKNOWN_ERROR';

export interface ErrorResponse {
  status: number;
  code: ErrorCode | string;
  message: string;
  timestamp: string;
}
