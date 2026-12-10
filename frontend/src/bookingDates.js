export function getBookingDateTimeMinimum(now = new Date(), leadMinutes = 30) {
  const earliest = new Date(now.getTime() + Math.max(0, Number(leadMinutes) || 0) * 60_000);
  const roundedTime = Math.ceil(earliest.getTime() / 300_000) * 300_000;
  const rounded = new Date(roundedTime);
  const localOffset = rounded.getTimezoneOffset() * 60_000;
  return new Date(rounded.getTime() - localOffset).toISOString().slice(0, 16);
}
