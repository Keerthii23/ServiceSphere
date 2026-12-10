import { describe, expect, it } from 'vitest';
import { getBookingDateTimeMinimum } from './bookingDates';

describe('getBookingDateTimeMinimum', () => {
  it('applies a lead time and rounds up to five-minute intervals', () => {
    const now = new Date(2026, 0, 10, 10, 2, 0);
    const result = getBookingDateTimeMinimum(now, 30);
    const expected = new Date(2026, 0, 10, 10, 35, 0);
    const localExpected = new Date(expected.getTime() - expected.getTimezoneOffset() * 60000)
      .toISOString().slice(0, 16);
    expect(result).toBe(localExpected);
  });

  it('does not let a negative lead time move the minimum into the past', () => {
    const now = new Date(2026, 0, 10, 10, 2, 0);
    const result = getBookingDateTimeMinimum(now, -15);
    const expected = new Date(2026, 0, 10, 10, 5, 0);
    const localExpected = new Date(expected.getTime() - expected.getTimezoneOffset() * 60000)
      .toISOString().slice(0, 16);
    expect(result).toBe(localExpected);
  });

  it('returns a datetime-local compatible value', () => {
    expect(getBookingDateTimeMinimum(new Date(2026, 0, 10, 10, 0, 0)))
      .toMatch(/^[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}$/);
  });
});
