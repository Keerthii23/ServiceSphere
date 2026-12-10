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
  it('ignores null and non-object booking rows in mixed API payloads', () => {
    expect(filterBookings([null, undefined, ...bookings]).map(booking => booking.id))
      .toEqual(bookings.map(booking => booking.id));
  });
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

  it('filters upcoming bookings using their scheduled date', () => {
    const now = new Date('2026-12-10T10:00:00');
    const dated = [
      { id: 10, status: 'PENDING', scheduledAt: '2026-12-11T10:00:00' },
      { id: 11, status: 'COMPLETED', scheduledAt: '2026-12-09T10:00:00' },
      { id: 12, status: 'PENDING', scheduledAt: 'invalid-date' }
    ];
    expect(filterBookings(dated, 'ALL', '', 'UPCOMING', now).map(item => item.id)).toEqual([10]);
  });

  it('filters past bookings and excludes invalid dates', () => {
    const now = new Date('2026-12-10T10:00:00');
    const dated = [
      { id: 10, status: 'PENDING', scheduledAt: '2026-12-11T10:00:00' },
      { id: 11, status: 'COMPLETED', scheduledAt: '2026-12-09T10:00:00' },
      { id: 12, status: 'PENDING', scheduledAt: 'invalid-date' }
    ];
    expect(filterBookings(dated, 'ALL', '', 'PAST', now).map(item => item.id)).toEqual([11]);
  });

  it('combines date, status, and text filters', () => {
    const now = new Date('2026-12-10T10:00:00');
    const dated = [
      { id: 20, status: 'PENDING', categoryName: 'Cleaning', scheduledAt: '2026-12-11T10:00:00' },
      { id: 21, status: 'ACCEPTED', categoryName: 'Cleaning', scheduledAt: '2026-12-11T11:00:00' },
      { id: 22, status: 'PENDING', categoryName: 'Plumbing', scheduledAt: '2026-12-09T10:00:00' }
    ];
    expect(filterBookings(dated, 'PENDING', 'clean', 'UPCOMING', now).map(item => item.id)).toEqual([20]);
  });

  it('does not mutate the original booking list', () => {
    const result = filterBookings(bookings, 'ACCEPTED');
    expect(result).not.toBe(bookings);
    expect(bookings).toHaveLength(6);
  });
});
