export function filterBookings(bookings, statusFilter = 'ALL') {
  if (!Array.isArray(bookings)) return [];
  if (!statusFilter || statusFilter === 'ALL') return bookings;
  return bookings.filter(booking => booking.status === statusFilter);
}
