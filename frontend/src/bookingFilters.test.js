import { describe, expect, it } from 'vitest';
import { filterBookings } from './bookingFilters';

const bookings = [
  { id: 1, status: 'PENDING', categoryName: 'Cleaning', providerName: 'Anita Rao', customerName: 'Ravi', serviceAddress: 'Guntur Road' },
  { id: 2, status: 'ACCEPTED', categoryName: 'Plumbing', providerName: 'Meera Das', customerName: 'Keerthi', serviceAddress: 'Vijayawada' },
  { id: 3, status: 'COMPLETED', categoryName: 'Cleaning', providerName: 'Ravi Kumar', customerName: 'Anita', serviceAddress: 'Tenali' },
  { id: 4, status: 'CANCELLED', categoryName: 'Electrical', providerName: 'Suresh', customerName: 'Meera', serviceAddress: 'Guntur East' },
  { id: 5, status: 'REJECTED', categoryName: 'Plumbing', providerName: 'Anita Rao', customerName: 'Kiran', serviceAddress: 'Mangalagiri' },
  { id: 6, status: 'PENDING', categoryName: 'Painting', providerName: 'Sita', customerName: 'Ravi', serviceAddress: 'Guntur' }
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
  it('searches provider and customer names without case sensitivity', () => {
    expect(filterBookings(bookings, 'ALL', 'ANITA').map(booking => booking.id)).toEqual([1, 3, 5]);
    expect(filterBookings(bookings, 'ALL', 'keerthi').map(booking => booking.id)).toEqual([2]);
  });

  it('searches category, address, and booking ID', () => {
    expect(filterBookings(bookings, 'ALL', 'plumbing').map(booking => booking.id)).toEqual([2, 5]);
    expect(filterBookings(bookings, 'ALL', '  guntur ').map(booking => booking.id)).toEqual([1, 4, 6]);
    expect(filterBookings(bookings, 'ALL', '6').map(booking => booking.id)).toEqual([6]);
  });

  it('combines status and text filters', () => {
    expect(filterBookings(bookings, 'PENDING', 'guntur').map(booking => booking.id)).toEqual([1, 6]);
  });

  it('ignores absent optional search fields safely', () => {
    expect(filterBookings([{ id: 7, status: 'PENDING' }], 'ALL', 'unknown')).toEqual([]);
  });

  it('does not mutate the original booking list', () => {
    const result = filterBookings(bookings, 'ACCEPTED');
    expect(result).not.toBe(bookings);
    expect(bookings).toHaveLength(6);
  });
});
