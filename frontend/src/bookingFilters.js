export function filterBookings(bookings, statusFilter = 'ALL', searchTerm = '') {
  if (!Array.isArray(bookings)) return [];
  const normalizedSearch = String(searchTerm ?? '').trim().toLowerCase();

  return bookings.filter(booking => {
    const matchesStatus = !statusFilter || statusFilter === 'ALL' || booking.status === statusFilter;
    const searchableFields = [
      booking.id,
      booking.categoryName,
      booking.providerName,
      booking.customerName,
      booking.serviceAddress,
      booking.description
    ];
    const matchesSearch = !normalizedSearch || searchableFields.some(value =>
      String(value ?? '').toLowerCase().includes(normalizedSearch)
    );
    return matchesStatus && matchesSearch;
  });
}
