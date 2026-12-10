import { describe, expect, it } from 'vitest';
import { filterReviews } from './reviewFilters';

const reviews = [
  { id: 1, customerName: 'Anita Rao', rating: 5, comment: 'Excellent cleaning service' },
  { id: 2, customerName: 'Ravi Kumar', rating: 3, comment: 'Arrived late but fixed the tap' },
  { id: 3, customerName: 'Meera Das', rating: 5, comment: 'Very professional' }
];

describe('filterReviews', () => {
  it('filters by exact rating', () => {
    expect(filterReviews(reviews, '5').map(review => review.id)).toEqual([1, 3]);
  });

  it('searches customer names and comments case-insensitively', () => {
    expect(filterReviews(reviews, 'ALL', 'TAP').map(review => review.id)).toEqual([2]);
  });

  it('combines rating and text filters', () => {
    expect(filterReviews(reviews, '5', 'professional').map(review => review.id)).toEqual([3]);
  });

  it('handles missing fields and empty review collections', () => {
    expect(filterReviews([{ id: 4 }], 'ALL', 'missing')).toEqual([]);
    expect(filterReviews([], 'ALL', '')).toEqual([]);
  });

  it('returns an empty list for non-array input and ignores malformed rows', () => {
    expect(filterReviews(null)).toEqual([]);
    expect(filterReviews({ rating: 5 })).toEqual([]);
    expect(filterReviews([null, undefined, ...reviews])).toEqual(reviews);
  });

  it('handles null fields and trims whitespace-only search queries', () => {
    expect(filterReviews([{ id: 9, customerName: null, comment: null }], 'ALL', 'x')).toEqual([]);
    expect(filterReviews(reviews, 'ALL', '   ')).toEqual(reviews);
  });

  it('does not mutate the supplied reviews', () => {
    const source = [...reviews];
    filterReviews(source, '5', '');
    expect(source).toEqual(reviews);
  });
});
