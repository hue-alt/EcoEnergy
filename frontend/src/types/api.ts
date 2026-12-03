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
  WIND: { label: 'Wind', color: 'mediumseagreen', isClean: true },
  SOLAR: { label: 'Solar', color: 'gold', isClean: true },
  NUCLEAR: { label: 'Nuclear', color: 'royalblue', isClean: true },
  HYDRO: { label: 'Hydro', color: 'deepskyblue', isClean: true },
  BIOMASS: { label: 'Biomass', color: 'olive', isClean: true },
  GAS: { label: 'Gas', color: 'darkorange', isClean: false },
  COAL: { label: 'Coal', color: 'crimson', isClean: false },
  IMPORTS: { label: 'Imports', color: 'mediumpurple', isClean: false },
  OTHER: { label: 'Other', color: 'saddlebrown', isClean: false },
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
