const columns = [
  ['Booking ID', booking => booking.id],
  ['Service', booking => booking.categoryName],
  ['Provider', booking => booking.providerName],
  ['Customer', booking => booking.customerName],
  ['Scheduled At', booking => booking.scheduledAt],
  ['Address', booking => booking.serviceAddress],
  ['Status', booking => booking.status],
  ['Hourly Rate', booking => booking.quotedHourlyRate]
];

function escapeCsv(value) {
  const normalized = value === null || value === undefined ? '' : String(value);
  return '"' + normalized.replace(/"/g, '""') + '"';
}

export function buildBookingsCsv(bookings = []) {
  const header = columns.map(([label]) => escapeCsv(label)).join(',');
  const rows = (bookings || []).map(booking =>
    columns.map(([, getValue]) => escapeCsv(getValue(booking))).join(',')
  );
  return [header, ...rows].join('\r\n');
}
