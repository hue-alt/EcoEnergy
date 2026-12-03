import { describe, expect, it } from 'vitest';
import type { BookingData, ChargerData } from '../types/api';
import {
  buildDayGridRows,
  buildMonthCalendarCells,
  computeDayBookingBlock,
  getGridDayBoundsMs,
} from './calendar';

const CHARGERS: ChargerData[] = [
  {
    id: 1,
    code: 'LON-SOHO-01',
    name: 'London Soho Ultra',
    location: 'London',
    powerKw: 150,
    connectorType: 'CCS',
  },
  {
    id: 2,
    code: 'LON-CAM-02',
    name: 'London Camden City',
    location: 'London',
    powerKw: 22,
    connectorType: 'Type 2',
  },
];

describe('calendar slot calculations', () => {
  it('clips midnight-crossing booking across consecutive days and ignores cancelled bookings', () => {
    const overnightBooking: BookingData = {
      id: 10,
      chargerId: 1,
      chargerCode: 'LON-SOHO-01',
      chargerName: 'London Soho Ultra',
      driverName: 'Jan',
      startTime: '2026-12-03T22:00:00Z',
      endTime: '2026-12-04T02:00:00Z',
      durationHours: 4,
      status: 'ACTIVE',
      estimatedCleanPerc: 81.2,
      createdAt: '2026-12-03T10:00:00Z',
    };

    const cancelledBooking: BookingData = {
      ...overnightBooking,
      id: 11,
      status: 'CANCELLED',
    };

    const day1Bounds = getGridDayBoundsMs('2026-12-03');
    const day2Bounds = getGridDayBoundsMs('2026-12-04');

    const day1Block = computeDayBookingBlock(
      overnightBooking,
      day1Bounds.dayStartMs,
      day1Bounds.dayEndMs,
    );
    const day2Block = computeDayBookingBlock(
      overnightBooking,
      day2Bounds.dayStartMs,
      day2Bounds.dayEndMs,
    );
    const cancelledBlock = computeDayBookingBlock(
      cancelledBooking,
      day1Bounds.dayStartMs,
      day1Bounds.dayEndMs,
    );

    expect(day1Block).not.toBeNull();
    expect(day1Block?.startSlot).toBe(44);
    expect(day1Block?.spanSlots).toBe(4);

    expect(day2Block).not.toBeNull();
    expect(day2Block?.startSlot).toBe(0);
    expect(day2Block?.spanSlots).toBe(4);

    expect(cancelledBlock).toBeNull();
  });

  it('places simultaneous bookings on different chargers cleanly on the day grid', () => {
    const booking1: BookingData = {
      id: 1,
      chargerId: 1,
      chargerCode: 'LON-SOHO-01',
      chargerName: 'London Soho Ultra',
      driverName: 'Anna',
      startTime: '2026-12-04T12:00:00Z',
      endTime: '2026-12-04T14:00:00Z',
      durationHours: 2,
      status: 'ACTIVE',
      estimatedCleanPerc: 70,
      createdAt: '2026-12-03T10:00:00Z',
    };
    const booking2: BookingData = {
      ...booking1,
      id: 2,
      chargerId: 2,
      chargerCode: 'LON-CAM-02',
      chargerName: 'London Camden City',
      driverName: 'Marek',
    };

    const rows = buildDayGridRows('2026-12-04', CHARGERS, [booking1, booking2]);
    const slot1200 = rows[24];
    const slot1230 = rows[25];
    const slot1400 = rows[28];

    expect(slot1200.slotLabel).toBe('12:00');
    expect(slot1200.cells[0]).toMatchObject({ kind: 'booking', block: { spanSlots: 4 } });
    expect(slot1200.cells[1]).toMatchObject({ kind: 'booking', block: { spanSlots: 4 } });

    expect(slot1230.cells[0]).toEqual({ kind: 'covered' });
    expect(slot1230.cells[1]).toEqual({ kind: 'covered' });

    expect(slot1400.cells[0]).toEqual({ kind: 'free' });
    expect(slot1400.cells[1]).toEqual({ kind: 'free' });
  });

  it('builds month calendar cells with leading offset and counts bookings per day', () => {
    const booking: BookingData = {
      id: 99,
      chargerId: 1,
      chargerCode: 'LON-SOHO-01',
      chargerName: 'London Soho Ultra',
      driverName: 'Ewa',
      startTime: '2026-12-03T12:00:00Z',
      endTime: '2026-12-03T14:00:00Z',
      durationHours: 2,
      status: 'ACTIVE',
      estimatedCleanPerc: 65,
      createdAt: '2026-12-03T10:00:00Z',
    };

    const { leadingEmpty, days } = buildMonthCalendarCells(2026, 11, [booking], 1);
    expect(leadingEmpty).toBe(1);
    expect(days).toHaveLength(31);
    expect(days[2]).toEqual({ dateStr: '2026-12-03', dayNumber: 3, bookingsCount: 1 });
    expect(days[3]).toEqual({ dateStr: '2026-12-04', dayNumber: 4, bookingsCount: 0 });
  });
});
