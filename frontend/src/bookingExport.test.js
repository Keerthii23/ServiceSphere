import { describe, expect, it } from 'vitest';
import { buildBookingsCsv } from './bookingExport';

describe('buildBookingsCsv', () => {
  it('writes a header and booking rows in a stable column order', () => {
    const csv = buildBookingsCsv([{
      id: 7,
      categoryName: 'Cleaning',
      providerName: 'Ravi',
      customerName: 'Anita',
      scheduledAt: '2026-12-12T10:00:00',
      serviceAddress: 'Guntur',
      status: 'PENDING',
      quotedHourlyRate: 250
    }]);

    expect(csv.split('\r\n')).toHaveLength(2);
    expect(csv).toContain('"Booking ID","Service","Provider","Customer"');
    expect(csv).toContain('"7","Cleaning","Ravi","Anita"');
    expect(csv).toContain('"PENDING","250"');
  });

  it('escapes quotes, commas, and line breaks and handles missing values', () => {
    const csv = buildBookingsCsv([{
      id: 8,
      categoryName: 'Repair, plumbing',
      providerName: 'A "Pro"',
      serviceAddress: 'Line one\nLine two'
    }]);

    expect(csv).toContain('"Repair, plumbing"');
    expect(csv).toContain('"A ""Pro"""');
    expect(csv).toContain('"Line one\nLine two"');
    expect(csv).toContain('""');
  });

  it('returns only the header when there are no bookings', () => {
    expect(buildBookingsCsv([]).split('\r\n')).toHaveLength(1);
  });
});
