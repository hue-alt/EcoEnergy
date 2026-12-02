export const GRID_TIME_ZONE = 'Europe/London';

const dateFormatter = new Intl.DateTimeFormat('en-CA', {
  timeZone: GRID_TIME_ZONE,
  year: 'numeric',
  month: '2-digit',
  day: '2-digit',
});

const dateTimeFormatter = new Intl.DateTimeFormat('en-GB', {
  timeZone: GRID_TIME_ZONE,
  year: 'numeric',
  month: '2-digit',
  day: '2-digit',
  hour: '2-digit',
  minute: '2-digit',
  hour12: false,
});

export function formatGridDate(isoTimestamp: string): string {
  return dateFormatter.format(new Date(isoTimestamp));
}

export function formatGridDateTime(isoTimestamp: string): string {
  return `${dateTimeFormatter.format(new Date(isoTimestamp))} (UK)`;
}

export function crossesGridMidnight(startIso: string, endIso: string): boolean {
  return formatGridDate(startIso) !== formatGridDate(endIso);
}
