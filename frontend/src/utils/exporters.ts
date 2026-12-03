import type { BookingData, ChargerData } from '../types/api';

function toIcsUtc(isoTimestamp: string): string {
  return new Date(isoTimestamp)
    .toISOString()
    .replace(/[-:]/g, '')
    .replace(/\.\d{3}Z$/, 'Z');
}

function escapeIcsText(value: string): string {
  return value
    .replace(/\\/g, '\\\\')
    .replace(/;/g, '\\;')
    .replace(/,/g, '\\,')
    .replace(/\r?\n/g, '\\n');
}

export function generateBookingIcs(
  booking: BookingData,
  charger: ChargerData | undefined,
  nowIso?: string,
): string {
  const chargerName = charger?.name ?? booking.chargerName;
  const chargerCode = charger?.code ?? booking.chargerCode;
  const location = charger?.location ?? chargerName;
  const dtStamp = toIcsUtc(nowIso ?? new Date().toISOString());

  const lines = [
    'BEGIN:VCALENDAR',
    'VERSION:2.0',
    'PRODID:-//EcoEnergy//EV Charging//EN',
    'BEGIN:VEVENT',
    `UID:booking-${booking.id}@ecoenergy.app`,
    `DTSTAMP:${dtStamp}`,
    `DTSTART:${toIcsUtc(booking.startTime)}`,
    `DTEND:${toIcsUtc(booking.endTime)}`,
    `SUMMARY:${escapeIcsText(`EV Charging - ${chargerName} (${chargerCode})`)}`,
    `LOCATION:${escapeIcsText(location)}`,
    `DESCRIPTION:${escapeIcsText(`Driver: ${booking.driverName}, Duration: ${booking.durationHours}h`)}`,
    'END:VEVENT',
    'END:VCALENDAR',
  ];

  return lines.join('\r\n');
}

function escapeCsvField(raw: string | number | null): string {
  if (raw === null) {
    return '';
  }
  const str = String(raw);
  if (/[",\r\n]/.test(str)) {
    return `"${str.replace(/"/g, '""')}"`;
  }
  return str;
}

export function generateBookingsCsv(bookings: BookingData[]): string {
  const headers = [
    'id',
    'chargerCode',
    'chargerName',
    'driverName',
    'startTime',
    'endTime',
    'durationHours',
    'status',
    'estimatedCleanPerc',
  ];

  const rows = [headers.join(',')];
  for (const booking of bookings) {
    const fields = [
      escapeCsvField(booking.id),
      escapeCsvField(booking.chargerCode),
      escapeCsvField(booking.chargerName),
      escapeCsvField(booking.driverName),
      escapeCsvField(booking.startTime),
      escapeCsvField(booking.endTime),
      escapeCsvField(booking.durationHours),
      escapeCsvField(booking.status),
      escapeCsvField(booking.estimatedCleanPerc),
    ];
    rows.push(fields.join(','));
  }

  return `\uFEFF${rows.join('\r\n')}`;
}

export function downloadTextFile(filename: string, content: string, mimeType: string): void {
  const blob = new Blob([content], { type: mimeType });
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = filename;
  document.body.appendChild(link);
  link.click();
  document.body.removeChild(link);
  URL.revokeObjectURL(url);
}
