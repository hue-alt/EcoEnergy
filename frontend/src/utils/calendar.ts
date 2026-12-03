import type { BookingData, ChargerData } from '../types/api';
import { gridDateTimeToIso, HALF_HOUR_SLOTS, shiftCalendarDate } from './dateTime';

const THIRTY_MINUTES_MS = 30 * 60_000;

export interface DayBookingBlock {
  booking: BookingData;
  startSlot: number;
  spanSlots: number;
  clampedStartIso: string;
  clampedEndIso: string;
}

export type CalendarCell =
  | { kind: 'booking'; block: DayBookingBlock }
  | { kind: 'covered' }
  | { kind: 'free' };

export interface CalendarGridRow {
  slotIndex: number;
  slotLabel: string;
  cells: CalendarCell[];
}

export function getGridDayBoundsMs(dateStr: string): { dayStartMs: number; dayEndMs: number } {
  const dayStartMs = Date.parse(gridDateTimeToIso(dateStr, '00:00'));
  const nextDateStr = shiftCalendarDate(dateStr, 1);
  const dayEndMs = Date.parse(gridDateTimeToIso(nextDateStr, '00:00'));
  return { dayStartMs, dayEndMs };
}

export function computeDayBookingBlock(
  booking: BookingData,
  dayStartMs: number,
  dayEndMs: number,
): DayBookingBlock | null {
  if (booking.status !== 'ACTIVE') {
    return null;
  }
  const bookingStartMs = Date.parse(booking.startTime);
  const bookingEndMs = Date.parse(booking.endTime);
  if (bookingEndMs <= dayStartMs || bookingStartMs >= dayEndMs) {
    return null;
  }

  const clampedStartMs = Math.max(bookingStartMs, dayStartMs);
  const clampedEndMs = Math.min(bookingEndMs, dayEndMs);
  const rawStartSlot = Math.floor((clampedStartMs - dayStartMs) / THIRTY_MINUTES_MS);
  const startSlot = Math.max(0, Math.min(HALF_HOUR_SLOTS.length - 1, rawStartSlot));
  const rawSpanSlots = Math.ceil((clampedEndMs - clampedStartMs) / THIRTY_MINUTES_MS);
  const spanSlots = Math.max(1, Math.min(HALF_HOUR_SLOTS.length - startSlot, rawSpanSlots));

  return {
    booking,
    startSlot,
    spanSlots,
    clampedStartIso: new Date(clampedStartMs).toISOString().replace('.000Z', 'Z'),
    clampedEndIso: new Date(clampedEndMs).toISOString().replace('.000Z', 'Z'),
  };
}

export function buildDayGridRows(
  dateStr: string,
  chargers: ChargerData[],
  bookings: BookingData[],
): CalendarGridRow[] {
  const { dayStartMs, dayEndMs } = getGridDayBoundsMs(dateStr);

  const blocksByCharger = new Map<number, DayBookingBlock[]>();
  for (const charger of chargers) {
    blocksByCharger.set(charger.id, []);
  }

  for (const booking of bookings) {
    const block = computeDayBookingBlock(booking, dayStartMs, dayEndMs);
    if (!block) {
      continue;
    }
    const list = blocksByCharger.get(booking.chargerId);
    if (list) {
      list.push(block);
    }
  }

  return HALF_HOUR_SLOTS.map((slotLabel, slotIndex) => {
    const cells: CalendarCell[] = chargers.map((charger) => {
      const blocks = blocksByCharger.get(charger.id) ?? [];
      const startingBlock = blocks.find((b) => b.startSlot === slotIndex);
      if (startingBlock) {
        return { kind: 'booking', block: startingBlock };
      }
      const coveringBlock = blocks.find(
        (b) => slotIndex > b.startSlot && slotIndex < b.startSlot + b.spanSlots,
      );
      if (coveringBlock) {
        return { kind: 'covered' };
      }
      return { kind: 'free' };
    });

    return {
      slotIndex,
      slotLabel,
      cells,
    };
  });
}

export interface MonthDayCell {
  dateStr: string;
  dayNumber: number;
  bookingsCount: number;
}

export function buildMonthCalendarCells(
  year: number,
  monthIndex: number,
  bookings: BookingData[],
  chargerIdFilter?: number | null,
): { leadingEmpty: number; days: MonthDayCell[] } {
  const firstDayUtc = new Date(Date.UTC(year, monthIndex, 1));
  const leadingEmpty = (firstDayUtc.getUTCDay() + 6) % 7;
  const daysInMonth = new Date(Date.UTC(year, monthIndex + 1, 0)).getUTCDate();

  const relevantBookings =
    chargerIdFilter !== undefined && chargerIdFilter !== null
      ? bookings.filter((b) => b.chargerId === chargerIdFilter)
      : bookings;

  const days: MonthDayCell[] = [];
  for (let day = 1; day <= daysInMonth; day++) {
    const monthStr = String(monthIndex + 1).padStart(2, '0');
    const dayStr = String(day).padStart(2, '0');
    const dateStr = `${year}-${monthStr}-${dayStr}`;
    const { dayStartMs, dayEndMs } = getGridDayBoundsMs(dateStr);

    let count = 0;
    for (const booking of relevantBookings) {
      if (computeDayBookingBlock(booking, dayStartMs, dayEndMs) !== null) {
        count++;
      }
    }
    days.push({
      dateStr,
      dayNumber: day,
      bookingsCount: count,
    });
  }

  return { leadingEmpty, days };
}
