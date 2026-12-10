import { describe, expect, it } from 'vitest';
import { sortProviders } from './providerDiscovery';

const providers = [
  { id: 1, fullName: 'Provider One', hourlyRate: 500 },
  { id: 2, fullName: 'Provider Two', hourlyRate: 250 },
  { id: 3, fullName: 'Provider Three', hourlyRate: 350 },
  { id: 4, fullName: 'Provider Four', hourlyRate: null }
];
const ratings = {
  1: { averageRating: 4.8, reviewCount: 10 },
  2: { averageRating: 4.2, reviewCount: 30 },
  3: { averageRating: 4.8, reviewCount: 25 }
};

describe('sortProviders', () => {
  it('preserves the original order for recommended sorting', () => {
    expect(sortProviders(providers).map(provider => provider.id)).toEqual([1, 2, 3, 4]);
  });

  it('sorts rated providers by average rating and then review count', () => {
    expect(sortProviders(providers, ratings, 'rating').map(provider => provider.id)).toEqual([3, 1, 2, 4]);
  });

  it('places providers without a rating after rated providers', () => {
    expect(sortProviders(providers, { 2: ratings[2] }, 'rating').map(provider => provider.id)).toEqual([2, 1, 3, 4]);
  });

  it('sorts by lowest hourly rate and leaves missing rates last', () => {
    expect(sortProviders(providers, {}, 'price-low').map(provider => provider.id)).toEqual([2, 3, 1, 4]);
  });

  it('sorts by highest hourly rate and leaves missing rates last', () => {
    expect(sortProviders(providers, {}, 'price-high').map(provider => provider.id)).toEqual([1, 3, 2, 4]);
  });

  it('does not mutate the source provider array', () => {
    const source = [...providers];
    sortProviders(source, {}, 'price-low');
    expect(source).toEqual(providers);
  });
});
