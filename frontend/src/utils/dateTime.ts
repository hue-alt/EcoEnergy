export const GRID_TIME_ZONE = 'Europe/London';

export const HALF_HOUR_SLOTS: readonly string[] = Array.from({ length: 48 }, (_, index) => {
  const hours = String(Math.floor(index / 2)).padStart(2, '0');
  const minutes = index % 2 === 0 ? '00' : '30';
  return `${hours}:${minutes}`;
});

const dateFormatter = new Intl.DateTimeFormat('en-CA', {
  timeZone: GRID_TIME_ZONE,
  year: 'numeric',
  month: '2-digit',
  day: '2-digit',
});

const dateTimeFormatterEn = new Intl.DateTimeFormat('en-GB', {
  timeZone: GRID_TIME_ZONE,
  year: 'numeric',
  month: '2-digit',
  day: '2-digit',
  hour: '2-digit',
  minute: '2-digit',
  hourCycle: 'h23',
});

const dateTimeFormatterPl = new Intl.DateTimeFormat('pl-PL', {
  timeZone: GRID_TIME_ZONE,
  year: 'numeric',
  month: '2-digit',
  day: '2-digit',
  hour: '2-digit',
  minute: '2-digit',
  hourCycle: 'h23',
});

const timeFormatter = new Intl.DateTimeFormat('en-GB', {
  timeZone: GRID_TIME_ZONE,
  hour: '2-digit',
  minute: '2-digit',
  hourCycle: 'h23',
});

const partsFormatter = new Intl.DateTimeFormat('en-CA', {
  timeZone: GRID_TIME_ZONE,
  year: 'numeric',
  month: '2-digit',
  day: '2-digit',
  hour: '2-digit',
  minute: '2-digit',
  hourCycle: 'h23',
});

function getZonedParts(utcMs: number): {
  year: number;
  month: number;
  day: number;
  hour: number;
  minute: number;
} {
  const parts = partsFormatter.formatToParts(new Date(utcMs));
  const lookup: Record<string, number> = {};
  for (const part of parts) {
    if (part.type !== 'literal') {
      lookup[part.type] = Number(part.value);
    }
  }
  return {
    year: lookup.year ?? 1970,
    month: lookup.month ?? 1,
    day: lookup.day ?? 1,
    hour: lookup.hour ?? 0,
    minute: lookup.minute ?? 0,
  };
}

export function formatGridDate(isoTimestamp: string): string {
  return dateFormatter.format(new Date(isoTimestamp));
}

export function formatGridDateTime(isoTimestamp: string, lang: 'pl' | 'en' = 'en'): string {
  const formatter = lang === 'pl' ? dateTimeFormatterPl : dateTimeFormatterEn;
  return `${formatter.format(new Date(isoTimestamp))} (UK)`;
}

export function formatGridTime(isoTimestamp: string): string {
  return timeFormatter.format(new Date(isoTimestamp));
}

export function getTodayGridDate(): string {
  return dateFormatter.format(new Date());
}

export function shiftCalendarDate(dateStr: string, deltaDays: number): string {
  const [year, month, day] = dateStr.split('-').map(Number);
  const shifted = new Date(Date.UTC(year, month - 1, day + deltaDays));
  return shifted.toISOString().slice(0, 10);
}

export function gridDateTimeToIso(dateStr: string, timeStr: string): string {
  const [year, month, day] = dateStr.split('-').map(Number);
  const [hour, minute] = timeStr.split(':').map(Number);
  const targetAsUtc = Date.UTC(year, month - 1, day, hour, minute, 0, 0);

  const first = getZonedParts(targetAsUtc);
  const firstAsUtc = Date.UTC(first.year, first.month - 1, first.day, first.hour, first.minute, 0, 0);
  const candidate = targetAsUtc - (firstAsUtc - targetAsUtc);

  const second = getZonedParts(candidate);
  const secondAsUtc = Date.UTC(
    second.year,
    second.month - 1,
    second.day,
    second.hour,
    second.minute,
    0,
    0,
  );
  const finalMs = candidate - (secondAsUtc - targetAsUtc);

  return new Date(finalMs).toISOString().replace('.000Z', 'Z');
}

export function isoToGridDateAndTime(isoTimestamp: string): { date: string; time: string } {
  const parts = getZonedParts(Date.parse(isoTimestamp));
  const date = `${String(parts.year).padStart(4, '0')}-${String(parts.month).padStart(2, '0')}-${String(parts.day).padStart(2, '0')}`;
  const time = `${String(parts.hour).padStart(2, '0')}:${String(parts.minute).padStart(2, '0')}`;
  return { date, time };
}

export function crossesGridMidnight(startIso: string, endIso: string): boolean {
  return formatGridDate(startIso) !== formatGridDate(endIso);
}
