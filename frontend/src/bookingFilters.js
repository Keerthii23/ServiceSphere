export function filterBookings(bookings, statusFilter = 'ALL', searchTerm = '', dateFilter = 'ALL', now = new Date()) {
  if (!Array.isArray(bookings)) return [];
  const normalizedSearch = String(searchTerm ?? '').trim().toLowerCase();

  return bookings.filter(booking => {
    if (!booking || typeof booking !== 'object') return false;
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
    const scheduledAt = booking.scheduledAt ? new Date(booking.scheduledAt) : null;
    const hasValidDate = scheduledAt && !Number.isNaN(scheduledAt.getTime());
    const matchesDate = dateFilter === 'ALL'
      || (dateFilter === 'UPCOMING' && hasValidDate && scheduledAt >= now)
      || (dateFilter === 'PAST' && hasValidDate && scheduledAt < now);
    return matchesStatus && matchesSearch && matchesDate;
  });
}
