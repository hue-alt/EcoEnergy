import { describe, expect, it } from 'vitest';
import type { BookingData, ChargerData } from '../types/api';
import { generateBookingIcs, generateBookingsCsv } from './exporters';

const SAMPLE_CHARGER: ChargerData = {
  id: 1,
  code: 'LON-SOHO-01',
  name: 'London Soho Ultra',
  location: 'London, Soho Square 12',
  powerKw: 150,
  connectorType: 'CCS',
};

const SAMPLE_BOOKING: BookingData = {
  id: 42,
  chargerId: 1,
  chargerCode: 'LON-SOHO-01',
  chargerName: 'London Soho Ultra',
  driverName: 'Anna "EV" Nowak, Jr',
  startTime: '2026-12-03T23:00:00Z',
  endTime: '2026-12-04T02:00:00Z',
  durationHours: 3,
  status: 'ACTIVE',
  estimatedCleanPerc: 78.5,
  createdAt: '2026-12-03T10:00:00Z',
};

describe('exporters', () => {
  it('generates valid RFC 5545 iCalendar content with CRLF line endings', () => {
    const ics = generateBookingIcs(SAMPLE_BOOKING, SAMPLE_CHARGER, '2026-12-03T10:05:00Z');
    const lines = ics.split('\r\n');

    expect(lines[0]).toBe('BEGIN:VCALENDAR');
    expect(lines).toContain('VERSION:2.0');
    expect(lines).toContain('BEGIN:VEVENT');
    expect(lines).toContain('UID:booking-42@ecoenergy.app');
    expect(lines).toContain('DTSTAMP:20261203T100500Z');
    expect(lines).toContain('DTSTART:20261203T230000Z');
    expect(lines).toContain('DTEND:20261204T020000Z');
    expect(lines).toContain('SUMMARY:EV Charging - London Soho Ultra (LON-SOHO-01)');
    expect(lines).toContain('LOCATION:London\\, Soho Square 12');
    expect(lines[lines.length - 1]).toBe('END:VCALENDAR');
  });

  it('generates UTF-8 BOM CSV and quotes fields containing commas and quotes', () => {
    const csv = generateBookingsCsv([SAMPLE_BOOKING]);

    expect(csv.startsWith('\uFEFF')).toBe(true);
    const rows = csv.slice(1).split('\r\n');
    expect(rows).toHaveLength(2);
    expect(rows[0]).toBe(
      'id,chargerCode,chargerName,driverName,startTime,endTime,durationHours,status,estimatedCleanPerc',
    );
    expect(rows[1]).toContain('"Anna ""EV"" Nowak, Jr"');
    expect(rows[1]).toContain(',2026-12-03T23:00:00Z,2026-12-04T02:00:00Z,3,ACTIVE,78.5');
  });
});
