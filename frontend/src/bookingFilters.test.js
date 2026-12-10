import { describe, expect, it } from 'vitest';
import { filterBookings } from './bookingFilters';

const bookings = [
  { id: 1, status: 'PENDING' },
  { id: 2, status: 'ACCEPTED' },
  { id: 3, status: 'COMPLETED' },
  { id: 4, status: 'CANCELLED' },
  { id: 5, status: 'REJECTED' },
  { id: 6, status: 'PENDING' }
];

describe('filterBookings', () => {
  it('returns all bookings when all statuses are selected', () => {
    expect(filterBookings(bookings, 'ALL')).toEqual(bookings);
  });
  it('filters bookings by an individual status', () => {
    expect(filterBookings(bookings, 'PENDING').map(booking => booking.id)).toEqual([1, 6]);
    expect(filterBookings(bookings, 'COMPLETED').map(booking => booking.id)).toEqual([3]);
  });
  it('returns an empty list when no booking has the selected status', () => {
    expect(filterBookings(bookings, 'UNKNOWN')).toEqual([]);
  });
  it('handles missing or non-array booking data safely', () => {
    expect(filterBookings(null, 'PENDING')).toEqual([]);
    expect(filterBookings(undefined)).toEqual([]);
  });
  it('does not mutate the original booking list', () => {
    const result = filterBookings(bookings, 'ACCEPTED');
    expect(result).not.toBe(bookings);
    expect(bookings).toHaveLength(6);
  });
});
