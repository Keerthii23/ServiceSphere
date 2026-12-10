import { describe, expect, it } from 'vitest';
import { filterProviders } from './providerDiscovery';

const categories = [
  { id: 1, name: 'Cleaning' },
  { id: 2, name: 'Plumbing' }
];
const providers = [
  { id: 10, fullName: 'Anita Rao', serviceArea: 'Guntur', bio: 'Home cleaning specialist', categories: ['Cleaning'] },
  { id: 11, fullName: 'Ravi Kumar', serviceArea: 'Vijayawada', bio: 'Pipe and tap repairs', categories: ['Plumbing'] },
  { id: 12, fullName: 'Meera Das', serviceArea: 'Guntur East', bio: 'General home services', categories: ['Cleaning', 'Plumbing'] }
];

describe('filterProviders', () => {
  it('filters providers by selected category', () => {
    expect(filterProviders(providers, categories, '2').map(provider => provider.id)).toEqual([11, 12]);
  });

  it('searches provider names without case sensitivity', () => {
    expect(filterProviders(providers, categories, '', 'RAVI').map(provider => provider.id)).toEqual([11]);
  });

  it('searches service areas and trims surrounding whitespace', () => {
    expect(filterProviders(providers, categories, '', '  guntur ').map(provider => provider.id)).toEqual([10, 12]);
  });

  it('searches professional biographies', () => {
    expect(filterProviders(providers, categories, '', 'tap repairs').map(provider => provider.id)).toEqual([11]);
  });

  it('combines category and text filters', () => {
    expect(filterProviders(providers, categories, '1', 'guntur').map(provider => provider.id)).toEqual([10, 12]);
  });

  it('returns no results for an unmatched search and handles missing provider categories', () => {
    expect(filterProviders([{ id: 13, fullName: 'No categories' }], categories, '', 'missing')).toEqual([]);
  });

  it('returns all providers when both filters are empty', () => {
    expect(filterProviders(providers, categories, '', '').map(provider => provider.id)).toEqual([10, 11, 12]);
  });
});
